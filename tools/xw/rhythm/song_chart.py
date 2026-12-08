"""Kamatsu Norio's songs: picks the liveliest stretch of a song, cuts it to .ogg, and charts it - notes on the beat.

usage: song_chart.py <in.mp3> <id> <sounds dir> <charts dir> [seconds]
Writes <sounds>/rhythm_<id>.ogg and <charts>/<id>.json: {"bpm", "offset" (ms of the first beat), "length" (ms),
"notes": [[ms, lane, strength(0-1)], ...]} - every onset strong enough, snapped to the eighth-note grid, lanes by
pitch (low left .. high right). The game thins/thickens it by difficulty.
"""
import json, os, subprocess, sys
import numpy as np

SR = 22050
HOP = 512

def load(path, start=0.0, dur=None):
    cmd = ["ffmpeg", "-v", "error", "-ss", str(start), "-i", path]
    if dur: cmd += ["-t", str(dur)]
    cmd += ["-ac", "1", "-ar", str(SR), "-f", "f32le", "-"]
    return np.frombuffer(subprocess.run(cmd, capture_output=True, check=True).stdout, dtype=np.float32)

def stft_mag(y):
    n = 2048
    win = np.hanning(n).astype(np.float32)
    frames = 1 + (len(y) - n) // HOP
    idx = np.arange(n)[None, :] + HOP * np.arange(frames)[:, None]
    return np.abs(np.fft.rfft(y[idx] * win, axis=1))

def flux(mag):
    lg = np.log1p(10 * mag)
    d = np.maximum(0, np.diff(lg, axis=0))
    f = d.sum(axis=1)
    f = np.concatenate([[0], f])
    f -= np.convolve(f, np.ones(16) / 16, mode="same")       # (local mean off)
    return np.maximum(0, f)

def tempo(env, fps):
    e = env - env.mean()
    ac = np.correlate(e, e, mode="full")[len(e) - 1:]
    best, bpm = -1, 120
    for b in np.arange(80, 181, 0.5):
        lag = 60 * fps / b
        i = int(round(lag))
        if i * 4 >= len(ac): continue
        score = ac[i] + 0.5 * ac[int(round(lag * 2))] + 0.25 * ac[int(round(lag / 2))]
        score *= np.exp(-0.5 * (np.log2(b / 120) / 1.0) ** 2)    # (a mild pull toward 120)
        if score > best: best, bpm = score, b
    return bpm

def phase(env, fps, bpm):
    period = 60 * fps / bpm
    best, off = -1, 0
    for o in np.arange(0, period, 0.25):
        pts = np.arange(o, len(env) - 1, period).astype(int)
        s = env[pts].sum()
        if s > best: best, off = s, o
    return off

def main():
    src, sid, snd_dir, chart_dir = sys.argv[1:5]
    seconds = float(sys.argv[5]) if len(sys.argv) > 5 else 24.0
    full = load(src)
    # the liveliest stretch: highest loudness + onset energy, away from the very start and end
    mag = stft_mag(full)
    env = flux(mag)
    fps = SR / HOP
    rms = np.sqrt(np.convolve(full ** 2, np.ones(HOP) / HOP, mode="same"))[::HOP][:len(env)]
    score = env / (env.max() + 1e-9) + rms / (rms.max() + 1e-9)
    win = int(seconds * fps)
    cs = np.concatenate([[0], np.cumsum(score)])
    lo, hi = int(len(score) * 0.08), max(int(len(score) * 0.08) + 1, len(score) - win - int(len(score) * 0.05))
    best = max(range(lo, hi), key=lambda i: cs[i + win] - cs[i]) if hi > lo else 0
    bpm_all = tempo(env, fps)
    period = 60 * fps / bpm_all
    off_all = phase(env, fps, bpm_all)
    # start on a downbeat (a whole number of bars from the first beat), leave a bar of lead-in
    k = max(0, int(np.ceil((best - off_all) / (period * 4))))
    start_frame = off_all + k * period * 4
    start_s = max(0.0, start_frame / fps - 60.0 / bpm_all * 4)   # (one bar before: the count-in)
    seg = load(src, start_s, seconds + 2)
    os.makedirs(snd_dir, exist_ok=True); os.makedirs(chart_dir, exist_ok=True)
    out_ogg = os.path.join(snd_dir, "rhythm_%s.ogg" % sid)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(start_s), "-t", str(seconds + 0.5), "-i", src, "-ac", "1", "-ar", "44100",
                    "-af", "afade=t=in:d=0.4,afade=t=out:st=%f:d=1.2" % (seconds - 0.8), "-c:a", "libvorbis", "-q:a", "4", out_ogg], check=True)
    # chart the cut
    m = stft_mag(seg)
    e = flux(m)
    bpm, off, bestS = bpm_all, 0, -1                               # (refined on the cut: the tempo and phase whose beats hit the most onset energy)
    for cand in np.arange(bpm_all - 3, bpm_all + 3, 0.05):
        o = phase(e, fps, cand)
        pts = np.arange(o, len(e) - 1, 60 * fps / cand).astype(int)
        sc = e[pts].sum() / max(1, len(pts))
        if sc > bestS: bestS, bpm, off = sc, cand, o
    per = 60 * fps / bpm
    eighth = per / 2
    freqs = np.fft.rfftfreq(2048, 1 / SR)
    bands = [(30, 160), (160, 600), (600, 2500), (2500, 9000)]
    notes = []
    thr = np.percentile(e, 70)
    t_end = int(seconds * fps) - int(per * 2)
    g = off
    while g < len(e) - 2 and g < t_end:
        i = int(round(g))
        if g >= per * 4 - 1:                                       # (nothing during the count-in bar)
            lo_i, hi_i = max(0, i - 2), min(len(e), i + 3)
            s = e[lo_i:hi_i].max()
            on_beat = abs(((g - off) / per) - round((g - off) / per)) < 0.01
            if s > thr * (0.8 if on_beat else 1.2):
                fr = m[min(i, len(m) - 1)]
                energy = [fr[(freqs >= a) & (freqs < b)].sum() for a, b in bands]
                lane = int(np.argmax(np.array(energy) * np.array([1.0, 1.1, 1.3, 1.6])))
                if notes and notes[-1][1] == lane and np.random.RandomState(i).rand() < 0.35: lane = (lane + 1 + i % 3) % 4
                strength = float(min(1.0, s / (e.max() + 1e-9) * 2))
                notes.append([int(round(g / fps * 1000)), lane, round(strength, 2)])
        g += eighth
    chart = {"bpm": round(bpm, 2), "offset": int(round(off / fps * 1000)), "length": int(seconds * 1000), "notes": notes}
    json.dump(chart, open(os.path.join(chart_dir, sid + ".json"), "w"))
    print(sid, "bpm", round(bpm, 1), "start %.1fs" % start_s, "notes", len(notes))

if __name__ == "__main__":
    main()
