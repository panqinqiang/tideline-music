"""Render an original eight-bar instrumental for offline playback."""
import math, struct, wave
rate=22050
chords=[(57,60,64),(53,57,60),(48,52,55),(55,59,62)]*2
with wave.open('assets/sample.wav','wb') as f:
    f.setparams((1,2,rate,0,'NONE','not compressed'))
    for bar,chord in enumerate(chords):
        for beat in range(8):
            frames=bytearray()
            for i in range(rate//4):
                t=i/rate
                notes=[(chord[beat%3]+12,.28),(chord[0]-12,.16)]
                signal=sum(level*math.sin(2*math.pi*440*2**((note-69)/12)*t) for note,level in notes)
                envelope=min(1,t*130)*math.exp(-8*t)*min(1,(.25-t)*50)
                frames.extend(struct.pack('<h',int(26000*signal*envelope)))
            f.writeframes(frames)
