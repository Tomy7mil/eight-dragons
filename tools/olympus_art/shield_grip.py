"""How a shield that is a model of tools/olympus_art lies in the hand: just as the one of the game does, at the side and raised."""
import math
import numpy as np

HANDS = {   # how the game itself holds its shield: turn, place, size; down at the side and raised
    'hold': {'thirdperson_right': ((0, 90, 0), (10, 6, -4), 1), 'thirdperson_left': ((0, 90, 0), (10, 6, 12), 1), 'firstperson_right': ((0, 180, 5), (-10, 1.75, -10), 1.25), 'firstperson_left': ((0, 180, 5), (10, 0, -10), 1.25)},
    'block': {'thirdperson_right': ((45, 155, 0), (-3.49, 11, -2), 1), 'thirdperson_left': ((45, 155, 0), (11.51, 7, 2.5), 1), 'firstperson_right': ((0, 180, -5), (-15, 3.25, -11), 1.25), 'firstperson_left': ((0, 180, -5), (5, 5, -11), 1.25)}}


def grips(third=1.0, first=1.0, lower=0.0):
    """ours lie in the hand as that one does. Its model looks to the south, with its middle in a corner of the block; ours look up from the fist: that is the whole difference"""
    c = lambda ax, d: (lambda q, w: np.array({'x': [[1, 0, 0], [0, q, -w], [0, w, q]], 'y': [[q, 0, w], [0, 1, 0], [-w, 0, q]], 'z': [[q, -w, 0], [w, q, 0], [0, 0, 1]]}[ax]))(math.cos(math.radians(d)), math.sin(math.radians(d)))
    out = {}
    for pose, hands in HANDS.items():
        d = {}
        for hand, (turn, at, size) in hands.items():
            k = -1 if hand.endswith('left') else 1; e = c('x', turn[0]) @ c('y', k * turn[1]) @ c('z', k * turn[2]); m = e @ np.array([[-1, 0, 0], [0, 0, 1], [0, 1, 0]]); t = np.array([k * at[0], at[1], at[2]], float) - e @ (np.ones(3) * 8 * size)
            y = math.asin(max(-1, min(1, m[0, 2]))); flat = abs(math.cos(y)) < 1e-6; x, z = (math.atan2(m[2, 1], m[1, 1]), 0) if flat else (math.atan2(-m[1, 2], m[2, 2]), math.atan2(-m[0, 1], m[0, 0])); near = hand.startswith('first')
            d[hand + 'hand'] = {'rotation': [round(math.degrees(x), 2), round(k * math.degrees(y), 2), round(k * math.degrees(z), 2)], 'translation': [round(k * t[0], 2), round(t[1] - (lower if near else 0), 2), round(t[2], 2)], 'scale': [round(size * (first if near else third), 3)] * 3}
        out[pose] = d
    return out
