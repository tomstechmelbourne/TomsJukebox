"""Make the 0.9.12 opening sounds for Tom's Jukebox (all synthesised here, no recordings from anyone).

Run: python3 tools/make_splash_sounds.py  → app/src/main/res/raw/splash_*.wav (mono, 16-bit, 44.1 kHz, ~1 s)
"""
import os
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
rng = np.random.default_rng(1985)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, a=0.005, r=0.4):
    x = np.ones(n)
    na = max(1, int(a * SR))
    x[:na] = np.linspace(0, 1, na)
    tt = np.arange(n) / SR
    return x * np.exp(-tt / r)


def pluck(freq, sec, decay=0.996, bright=0.5):
    """Karplus–Strong plucked string."""
    n = int(SR * sec)
    p = max(2, int(SR / freq))
    buf = rng.uniform(-1, 1, p) * bright + rng.uniform(-1, 1, p) * (1 - bright) * 0.3
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % p]
        buf[i % p] = decay * 0.5 * (buf[i % p] + buf[(i + 1) % p])
    return out


def save(name, x, gain=0.8):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    fade = int(0.03 * SR)
    x[-fade:] *= np.linspace(1, 0, fade)
    with wave.open(os.path.join(OUT, name), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((x * 32767).astype("<i2").tobytes())
    print(name, f"{len(x) / SR:.2f}s")


def cassette():
    # the Play key: a mechanical clunk, then the capstan motor and tape hiss for a moment
    n = int(SR * 1.1)
    x = np.zeros(n)
    click = rng.normal(0, 1, int(0.012 * SR)) * np.exp(-np.arange(int(0.012 * SR)) / (0.002 * SR))
    thump = np.sin(2 * np.pi * 90 * t(0.08)) * np.exp(-t(0.08) / 0.02)
    x[:len(click)] += click * 0.35
    x[:len(thump)] += thump * 0.4
    k = int(0.05 * SR)
    x[k + 0:k + len(click)] += click * 0.2          # the second latch
    tt = t(1.1 - 0.12)
    motor = (np.sin(2 * np.pi * 50 * tt) * 0.12 + np.sin(2 * np.pi * 100 * tt) * 0.06) * np.minimum(1, tt / 0.15)
    hiss = rng.normal(0, 1, len(tt))
    hiss = np.convolve(hiss, np.ones(4) / 4, "same") * 0.05 * np.minimum(1, tt / 0.2)
    s = int(0.12 * SR)
    x[s:s + len(tt)] += (motor + hiss) * np.exp(-tt / 0.6)
    save("splash_cassette.wav", x, 0.7)


def radio_tune():
    # dial sweep: static and whistles, then a station locks in with a warm tone
    tt = t(1.15)
    n = len(tt)
    static = rng.normal(0, 1, n)
    static = np.convolve(static, np.ones(3) / 3, "same")
    lock = int(0.6 * SR)
    s_env = np.ones(n)
    s_env[lock:] = np.exp(-(tt[lock:] - tt[lock]) / 0.05)
    whistle_f = 2400 - 1900 * np.minimum(1, tt / 0.6)
    whistle = np.sin(2 * np.pi * np.cumsum(whistle_f) / SR) * 0.25 * (tt < 0.6)
    tone = np.zeros(n)
    tl = tt[lock:] - tt[lock]
    for f, a in ((261.6, 1), (329.6, 0.6), (392.0, 0.5)):
        tone[lock:] += a * np.sin(2 * np.pi * f * tl)
    tone[lock:] *= np.minimum(1, tl / 0.05) * np.exp(-tl / 0.35)
    x = static * 0.35 * s_env * np.minimum(1, tt / 0.05) + whistle * s_env + tone * 0.5
    save("splash_tune.wav", x, 0.75)


def dan_tranh():
    # one note on a zither, with the left-hand bend (nhấn) that makes it sound Vietnamese
    sec = 1.2
    base = 392.0
    n = int(SR * sec)
    # pluck at base, then bend up a whole tone and back by resampling a long pluck
    raw = pluck(base, sec + 0.3, decay=0.9985, bright=0.8)
    tt = np.arange(n) / SR
    bend = np.ones(n)
    bend[(tt > 0.25)] = 1 + 0.12 * np.sin(np.pi * np.clip((tt[tt > 0.25] - 0.25) / 0.6, 0, 1))
    pos = np.cumsum(bend)
    pos = pos[pos < len(raw) - 1]
    x = np.interp(pos, np.arange(len(raw)), raw)
    x *= env(len(x), 0.002, 0.7)
    save("splash_dantranh.wav", x, 0.8)


def guitar():
    # one down-strum of an open G major chord
    notes = [98.0, 123.5, 146.8, 196.0, 246.9, 392.0]
    sec = 1.3
    n = int(SR * sec)
    x = np.zeros(n)
    for i, f in enumerate(notes):
        d = int(i * 0.018 * SR)
        s = pluck(f, sec, decay=0.9975, bright=0.6)
        x[d:] += s[:n - d] * (0.9 if i < 3 else 0.7)
    x *= env(n, 0.002, 0.8)
    save("splash_guitar.wav", x, 0.8)


def amp():
    # power switch click, tube amp hum swelling as it warms up, then a soft low chord
    tt = t(1.2)
    n = len(tt)
    x = np.zeros(n)
    click = rng.normal(0, 1, int(0.01 * SR)) * np.exp(-np.arange(int(0.01 * SR)) / (0.0015 * SR))
    x[:len(click)] += click * 0.4
    warm = np.minimum(1, tt / 0.5)
    hum = (np.sin(2 * np.pi * 50 * tt) * 0.5 + np.sin(2 * np.pi * 150 * tt) * 0.15) * warm * 0.25
    x += hum * np.exp(-np.maximum(0, tt - 0.7) / 0.25) * 1.6
    s = int(0.45 * SR)
    tl = tt[s:] - tt[s]
    ch = np.zeros(len(tl))
    for f, a in ((130.8, 1), (196.0, 0.7), (261.6, 0.5), (329.6, 0.35)):
        ch += a * np.sin(2 * np.pi * f * tl) + 0.2 * a * np.sin(4 * np.pi * f * tl)
    x[s:] += ch * np.minimum(1, tl / 0.08) * np.exp(-tl / 0.45) * 0.35
    save("splash_amp.wav", x, 0.75)


if __name__ == "__main__":
    cassette()
    radio_tune()
    dan_tranh()
    guitar()
    amp()
