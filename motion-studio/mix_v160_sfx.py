import array
import math
import random
import wave

SR = 48000
FPS = 30.0
TOTAL_FRAMES = 2560


def make_air_whoosh(dur_s=0.34):
    n = int(dur_s * SR)
    rng = random.Random(42)
    raw = [rng.uniform(-1.0, 1.0) for _ in range(n)]
    hann = [0.5 * (1.0 - math.cos(2.0 * math.pi * k / 10.0)) for k in range(11)]
    hsum = sum(hann)
    hann = [h / hsum for h in hann]
    for _ in range(2):
        filt = [0.0] * n
        for i in range(5, n - 5):
            filt[i] = sum(raw[i - 5 + k] * hann[k] for k in range(11))
        raw = filt
    peak_idx = int(n * 0.42)
    out = []
    for i in range(n):
        t = i / max(1, n - 1)
        env = math.sin(math.pi * t) ** 1.6
        v = raw[i] * env * 2.8
        out.append([v, v])
    return out, peak_idx


def make_pop(dur_s=0.11):
    n = int(dur_s * SR)
    out = []
    for i in range(n):
        t = i / SR
        freq = 360.0 + 520.0 * math.exp(-t * 48.0)
        env = math.exp(-t * 36.0) * (1.0 - math.exp(-t * 450.0))
        v = math.sin(2.0 * math.pi * freq * t) * env * 0.72
        out.append([v, v])
    return out, int(0.008 * SR)


def make_key_click(dur_s=0.042):
    n = int(dur_s * SR)
    rng = random.Random(101)
    out = []
    for i in range(n):
        t = i / SR
        env = math.exp(-t * 140.0)
        body = math.sin(2.0 * math.pi * 1900.0 * t) * 0.45
        tick = rng.uniform(-1.0, 1.0) * 0.55
        v = (body + tick) * env * 0.42
        out.append([v, v])
    return out, int(0.003 * SR)


def make_crisp_click(dur_s=0.065):
    n = int(dur_s * SR)
    out = []
    for i in range(n):
        t = i / SR
        env = math.exp(-t * 95.0)
        v = (
            math.sin(2.0 * math.pi * 1280.0 * t) * 0.55
            + math.sin(2.0 * math.pi * 2560.0 * t) * 0.35
        ) * env * 0.65
        out.append([v, v])
    return out, int(0.003 * SR)


def make_glass_chime(dur_s=0.38):
    n = int(dur_s * SR)
    out = []
    for i in range(n):
        t = i / SR
        env = math.exp(-t * 11.0) * (1.0 - math.exp(-t * 320.0))
        v = (
            math.sin(2.0 * math.pi * 880.0 * t) * 0.48
            + math.sin(2.0 * math.pi * 1318.5 * t) * 0.36
            + math.sin(2.0 * math.pi * 1760.0 * t) * 0.16
        ) * env * 0.52
        out.append([v, v])
    return out, int(0.010 * SR)


def pitch_shift(clip, ratio):
    n_out = max(64, int(len(clip) / ratio))
    out = []
    max_amp = -1.0
    peak_idx = 0
    for i in range(n_out):
        pos = i * (len(clip) - 1) / max(1, n_out - 1)
        i0 = int(pos)
        i1 = min(i0 + 1, len(clip) - 1)
        frac = pos - i0
        l = clip[i0][0] * (1.0 - frac) + clip[i1][0] * frac
        r = clip[i0][1] * (1.0 - frac) + clip[i1][1] * frac
        out.append([l, r])
        amp = abs(l) + abs(r)
        if amp > max_amp:
            max_amp = amp
            peak_idx = i
    return out, peak_idx


def place(buf_l, buf_r, frame_num, clip, peak_idx, gain=0.78, pan=0.0):
    target = int((frame_num / FPS) * SR)
    start = target - peak_idx
    c0 = max(0, -start)
    i0 = max(0, start)
    L = min(len(clip) - c0, len(buf_l) - i0)
    if L <= 0:
        return
    gl = gain * math.sqrt(0.5 * (1.0 - pan)) * 1.414
    gr = gain * math.sqrt(0.5 * (1.0 + pan)) * 1.414
    for k in range(L):
        buf_l[i0 + k] += clip[c0 + k][0] * gl
        buf_r[i0 + k] += clip[c0 + k][1] * gr


def place_cascade(buf_l, buf_r, frames, base_clip, base_pitch=0.98, step=0.06, gain=0.40):
    n = len(frames)
    for idx, fr in enumerate(frames):
        pc, pp = pitch_shift(base_clip, base_pitch + idx * step)
        pan = ((idx / max(1, n - 1)) - 0.5) * 0.36 if n > 1 else 0.0
        place(buf_l, buf_r, fr, pc, pp, gain=gain, pan=pan)


def place_typing(buf_l, buf_r, start_f, count, key_clip, step=3.6, gain=0.34):
    for i in range(count):
        kc, kp = pitch_shift(key_clip, 0.96 + ((i * 7) % 5) * 0.025)
        fr = start_f + i * step + (i % 3) * 0.3
        place(buf_l, buf_r, fr, kc, kp, gain=gain)


def main():
    with wave.open("public/vo_v160_stereo.wav", "rb") as w:
        assert w.getframerate() == SR
        assert w.getnchannels() == 2
        raw = array.array("h", w.readframes(w.getnframes()))

    total_samples = int((TOTAL_FRAMES / FPS) * SR)
    buf_l = [0.0] * total_samples
    buf_r = [0.0] * total_samples

    n_vo = min(total_samples, len(raw) // 2)
    # Normalize ElevenLabs VO smoothly so final mix hits ~ -16 dBFS RMS and <= -1.7 dBFS Peak
    vo_gain = 4.4
    for i in range(n_vo):
        buf_l[i] = (raw[2 * i] / 32768.0) * vo_gain
        buf_r[i] = (raw[2 * i + 1] / 32768.0) * vo_gain

    whoosh, whoosh_pk = make_air_whoosh(0.34)
    micro_whoosh, micro_pk = make_air_whoosh(0.22)
    pop, pop_pk = make_pop(0.11)
    key_clip, _ = make_key_click(0.042)
    click, click_pk = make_crisp_click(0.065)
    chime, chime_pk = make_glass_chime(0.38)

    # 1. Act transition air whooshes at exact pause midpoints
    for fr in [227, 646, 1034, 1499, 1968, 2254]:
        place(buf_l, buf_r, fr, whoosh, whoosh_pk, gain=0.44)

    # 2. Micro-swooshes on focal zoom pushes & slides
    for fr in [78, 327, 731, 1359, 1561, 2030]:
        place(buf_l, buf_r, fr, micro_whoosh, micro_pk, gain=0.25)

    # 3. Act 1: 3 highlight pills cascade + phone slide chime
    place_cascade(buf_l, buf_r, [20, 34, 48], pop, gain=0.38)
    place(buf_l, buf_r, 82, chime, chime_pk, gain=0.28)

    # 4. Act 2 (from 227): 4 spec items cascade, knob drag haptics, (+) click + modal chime
    place_cascade(buf_l, buf_r, [347, 361, 375, 389], pop, gain=0.36)
    place(buf_l, buf_r, 452, click, click_pk, gain=0.42)
    for idx, fr in enumerate([475, 495, 515]):
        hc, hp = pitch_shift(click, 1.05 + idx * 0.06)
        place(buf_l, buf_r, fr, hc, hp, gain=0.34, pan=(idx - 1) * 0.18)
    place(buf_l, buf_r, 567, click, click_pk, gain=0.48)
    place(buf_l, buf_r, 569, chime, chime_pk, gain=0.30)

    # 5. Act 3 (from 646): Wallet card taps + eye toggle
    place(buf_l, buf_r, 842, click, click_pk, gain=0.46)
    place(buf_l, buf_r, 846, micro_whoosh, micro_pk, gain=0.24)
    place(buf_l, buf_r, 902, click, click_pk, gain=0.46)
    place(buf_l, buf_r, 906, micro_whoosh, micro_pk, gain=0.24)
    place(buf_l, buf_r, 994, click, click_pk, gain=0.44)

    # 6. Act 4 (from 1034): Success check chime + mode switches + Batalkan click
    place(buf_l, buf_r, 1066, chime, chime_pk, gain=0.34)
    place(buf_l, buf_r, 1232, pop, pop_pk, gain=0.40)
    place(buf_l, buf_r, 1286, pop, pop_pk, gain=0.40)
    place(buf_l, buf_r, 1452, click, click_pk, gain=0.50)
    place(buf_l, buf_r, 1454, chime, chime_pk, gain=0.28)

    # 7. Act 5 (from 1499): Typing bursts + multi-line paste cascade + WhatsApp share chime
    place_typing(buf_l, buf_r, 1571, 13, key_clip, step=3.5, gain=0.34)
    place(buf_l, buf_r, 1620, chime, chime_pk, gain=0.26)
    place_typing(buf_l, buf_r, 1677, 18, key_clip, step=3.1, gain=0.34)
    place(buf_l, buf_r, 1738, chime, chime_pk, gain=0.26)
    place_cascade(buf_l, buf_r, [1804, 1814, 1824, 1834], pop, gain=0.36)
    place(buf_l, buf_r, 1893, chime, chime_pk, gain=0.32)

    # 8. Act 6 (from 1968): Push notification chime + Tunda click + Insights cascade
    place(buf_l, buf_r, 2012, chime, chime_pk, gain=0.32)
    place(buf_l, buf_r, 2096, click, click_pk, gain=0.48)
    place(buf_l, buf_r, 2098, pop, pop_pk, gain=0.34)
    place_cascade(buf_l, buf_r, [2138, 2152, 2168, 2184], pop, gain=0.36)

    # 9. Act 7 (from 2254): Badges cascade + comment typing + Send click + Reply chime
    place_cascade(buf_l, buf_r, [2270, 2332, 2356], pop, gain=0.38)
    place(buf_l, buf_r, 2398, micro_whoosh, micro_pk, gain=0.24)
    place_typing(buf_l, buf_r, 2436, 4, key_clip, step=5.0, gain=0.38)
    place(buf_l, buf_r, 2470, click, click_pk, gain=0.52)
    place(buf_l, buf_r, 2480, chime, chime_pk, gain=0.36)

    # Soft-knee mastering + write 48kHz stereo WAV
    out_arr = array.array("h")
    peak = 0.0
    sq_sum = 0.0
    for i in range(total_samples):
        l = math.tanh(buf_l[i] * 1.04) * 0.94
        r = math.tanh(buf_r[i] * 1.04) * 0.94
        peak = max(peak, abs(l), abs(r))
        sq_sum += l * l + r * r
        out_arr.append(max(-32767, min(32767, int(round(l * 32767.0)))))
        out_arr.append(max(-32767, min(32767, int(round(r * 32767.0)))))

    rms = math.sqrt(sq_sum / (2 * total_samples))
    peak_db = 20.0 * math.log10(max(1e-9, peak))
    rms_db = 20.0 * math.log10(max(1e-9, rms))

    with wave.open("public/master_v160_audio.wav", "wb") as out_w:
        out_w.setnchannels(2)
        out_w.setsampwidth(2)
        out_w.setframerate(SR)
        out_w.writeframes(out_arr.tobytes())

    print(f"Mastered public/master_v160_audio.wav | Peak: {peak_db:.2f} dBFS | RMS: {rms_db:.2f} dBFS")


if __name__ == "__main__":
    main()
