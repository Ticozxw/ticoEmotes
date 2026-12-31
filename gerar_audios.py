# Gera batidas originais de 4 s (mono, 120 BPM). Requer numpy e ffmpeg.
import numpy as np, subprocess, os
SR = 44100
OUT = 'src/main/resources/assets/ticoemotes/sounds'
rng = np.random.default_rng(7)

def t(d): return np.arange(int(SR * d)) / SR
def kick(): x = t(.18); return np.sin(2*np.pi*(50*x + 3*(1-np.exp(-x*30)))) * np.exp(-x*18)
def snare(): x = t(.14); return rng.uniform(-1, 1, len(x)) * np.exp(-x*28) * .6
def hat(): x = t(.05); return np.diff(rng.uniform(-1, 1, len(x)+1)) * np.exp(-x*80) * .25
def note(f, d=.22): x = t(d); return np.sign(np.sin(2*np.pi*f*x)) * np.exp(-x*9) * .22

SONGS = {  # passos de 1/16 (0,125 s): bumbo, caixa, chimbal, melodia
    'jamal':         ([0,3,6,8,11,14], [4,12], range(0,16,1), [220,0,262,0,330,0,262,294]),
    'bailao':        ([0,4,8,12], [3,7,11,15], range(2,16,4), [392,440,494,440,392,330,294,330]),
    'default_dance': ([0,6,8], [4,12], range(0,16,2), [330,392,0,330,440,0,392,294]),
    'orange':        ([0,5,8,13], [4,12], range(0,16,2), [523,0,392,440,0,349,392,0]),
}
os.makedirs(OUT, exist_ok=True)
for name, (k, s, h, mel) in SONGS.items():
    mix = np.zeros(SR * 4)
    def add(step, w):
        a = int(step * .125 * SR); n = min(len(w), len(mix) - a); mix[a:a+n] += w[:n]
    for bar in range(2):
        for i in k: add(bar*16+i, kick())
        for i in s: add(bar*16+i, snare())
        for i in h: add(bar*16+i, hat())
        for i, f in enumerate(mel):
            if f: add(bar*16+i*2, note(f))
    pcm = (mix / np.abs(mix).max() * .8 * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','s16le','-ar',str(SR),'-ac','1','-i','-',
                    '-c:a','libvorbis','-q:a','4',f'{OUT}/{name}.ogg'], input=pcm, check=True)
