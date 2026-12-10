"""Convierte la traza GPS de una vuelta en el JSON de la ruta circular.

- Suaviza la traza (promedio móvil) para que el trazado quede más lineal.
- Quita las pausas que no son paradas (tráfico, peatones).
- Reparte el tiempo de parada para que la vuelta dure DURACION_OBJETIVO (haya parado o no en la grabación).

Uso: python3 construir_ruta.py traza.gpx salida.json
"""
import json
import math
import re
import sys
from datetime import datetime

DURACION_OBJETIVO = 33 * 60  # sale en :45 y termina en :18 -> la vuelta dura 33 min
# El tiempo de cada parada se calcula para que la vuelta dure exactamente DURACION_OBJETIVO
VENTANA = 5         # puntos del promedio móvil para suavizar
PASO_SALIDA = 2     # guardar un punto cada N segundos en el JSON

# Paradas: (nombre, tipo, valor)
#   "ventana": (t_inicio, t_fin) en segundos de la grabación, donde el bus sí se detuvo
#   "insertar": t en segundos de la grabación, donde hay que agregar la detención
# Una parada por la que el bus pasa dos veces lleva el mismo nombre las dos veces (un solo pin en el mapa).
INICIO = "Sección de Transporte"  # de donde sale y a donde vuelve el bus
PARADAS = [
    ("Colegio IPARM",                  "insertar", 80),
    ("Portería Calle 26",              "ventana",  (234, 248)),
    ("Portería Calle 45 (Carrera 30)", "ventana",  (345, 397)),
    ("Edificio Uriel Gutiérrez",       "ventana",  (742, 768)),
    ("CASE",                           "ventana",  (991, 1013)),
    ("Portería Carrera 45",                 "ventana",  (1185, 1191)),
    ("Portería Calle 26",              "insertar", 1371),
    ("Portería Calle 45 (Carrera 30)", "insertar", 1462),
]
# Días: 1 = lunes ... 7 = domingo (ISO). Sin servicio sábados ni domingos.
# El bus sale una vez por hora, siempre en el minuto :45, desde el punto de inicio.
HORARIO = [
    {"dias": [1, 2, 3, 4], "primeraSalida": "06:45", "ultimaSalida": "16:45"},
    {"dias": [5],          "primeraSalida": "06:45", "ultimaSalida": "15:45"},
]
INTERVALO_SALIDAS = 3600  # segundos entre salidas
# Pausas que no son paradas: se eliminan
PAUSAS_A_QUITAR = [(428, 433), (672, 676), (700, 702), (1273, 1280)]


def leer_gpx(ruta):
    s = open(ruta, encoding="utf-8").read()
    pts = re.findall(r'<trkpt lat="([\d.-]+)" lon="([\d.-]+)">.*?<time>(.*?)</time>', s)
    t0 = datetime.fromisoformat(pts[0][2].replace("Z", ""))
    return [(int((datetime.fromisoformat(p[2].replace("Z", "")) - t0).total_seconds()),
             float(p[0]), float(p[1])) for p in pts]


def suavizar(P, n):
    h = n // 2
    out = []
    for i, (t, _, _) in enumerate(P):
        seg = P[max(0, i - h):i + h + 1]
        out.append((t, sum(p[1] for p in seg) / len(seg), sum(p[2] for p in seg) / len(seg)))
    return out


def construir(P):
    # 1) tiempo en movimiento (sin paradas ni pausas) para repartir el resto entre las paradas
    quitar = set()
    for a, b in PAUSAS_A_QUITAR:
        quitar |= set(range(a + 1, b + 1))
    for _, tipo, v in PARADAS:
        if tipo == "ventana":
            quitar |= set(range(v[0] + 1, v[1] + 1))
    movimiento = sum(1 for i in range(1, len(P)) if P[i][0] not in quitar) * 1
    total_paradas = DURACION_OBJETIVO - movimiento
    if total_paradas < 0:
        raise SystemExit(f"La vuelta en movimiento ya dura {movimiento} s, más que el objetivo")
    base, resto = divmod(total_paradas, len(PARADAS))
    dwells = [base + (1 if i < resto else 0) for i in range(len(PARADAS))]

    eventos = {}  # t_original -> ("parada", índice en PARADAS) | ("saltar",)
    for a, b in PAUSAS_A_QUITAR:
        for t in range(a + 1, b + 1):
            eventos[t] = ("saltar",)
    for i, (_, tipo, v) in enumerate(PARADAS):
        if tipo == "insertar":
            eventos[v] = ("parada", i)
        else:
            a, b = v
            eventos[a] = ("parada", i)
            for t in range(a + 1, b + 1):
                eventos[t] = ("saltar",)

    puntos, paradas = [], []
    t_nuevo, t_prev = 0, P[0][0]
    for t, lat, lon in P:
        ev = eventos.get(t)
        if ev and ev[0] == "saltar":
            t_prev = t
            continue
        t_nuevo += t - t_prev
        t_prev = t
        puntos.append({"t": t_nuevo, "lat": round(lat, 6), "lon": round(lon, 6)})
        if ev and ev[0] == "parada":
            i = ev[1]
            paradas.append({"nombre": PARADAS[i][0], "lat": round(lat, 6), "lon": round(lon, 6),
                            "llegada": t_nuevo, "salida": t_nuevo + dwells[i]})
            t_nuevo += dwells[i]
            puntos.append({"t": t_nuevo, "lat": round(lat, 6), "lon": round(lon, 6)})

    # reducir a un punto cada PASO_SALIDA s, sin perder llegadas/salidas de paradas
    clave = {p["llegada"] for p in paradas} | {p["salida"] for p in paradas}
    reducidos = [p for i, p in enumerate(puntos)
                 if i == 0 or i == len(puntos) - 1 or p["t"] % PASO_SALIDA == 0 or p["t"] in clave]
    return {
        "inicio": INICIO,
        "duracionVuelta": puntos[-1]["t"],
        "segundosPorParada": base,
        "puntos": reducidos,
        "paradas": paradas,
        "horario": HORARIO,
        "intervaloSalidas": INTERVALO_SALIDAS,
    }


if __name__ == "__main__":
    P = suavizar(leer_gpx(sys.argv[1]), VENTANA)
    ruta = construir(P)
    json.dump(ruta, open(sys.argv[2], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print("Duración de la vuelta:", ruta["duracionVuelta"], "s")
    for p in ruta["paradas"]:
        print(f'{p["nombre"]:32s} llega {p["llegada"]:5d} s  sale {p["salida"]:5d} s')
