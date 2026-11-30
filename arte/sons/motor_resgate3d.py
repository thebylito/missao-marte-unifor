"""Loop autoral de propulsão; não usa gravações ou dependências externas."""
import math
import random
import struct
import wave
from pathlib import Path

path = Path(__file__).resolve().parents[2] / 'assets/resgate3d/motor.wav'
rng = random.Random(91)
rate = 22050
size = rate * 2
noise = [rng.uniform(-1, 1) for _ in range(size)]
low = 0
frames = bytearray()
for i in range(size):
    t = i / rate
    low = low * .86 + noise[i] * .14
    envelope = min(1, i / 120, (size - i - 1) / 120)
    value = envelope * (.24 * math.sin(math.tau * 44 * t)
                        + .12 * math.sin(math.tau * 88 * t) + .32 * low)
    frames.extend(struct.pack('<h', int(32760 * value)))
with wave.open(str(path), 'wb') as out:
    out.setnchannels(1)
    out.setsampwidth(2)
    out.setframerate(rate)
    out.writeframes(frames)
print(path)
