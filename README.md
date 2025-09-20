# Boring Project Ep.4 — Java DSP Playground 🎛️

> *"what if we just... built a spectrogram in java?"*

hey. welcome to episode 4 of my boring projects series, where I build things when I can't sleep and pretend they're not interesting.

this one's about java. yeah, java. the language everyone loves to hate but secretly still uses everywhere. java turned 30 this year (2025), got some new features, and i got nostalgic. so here we are.
This time, Ep.4 is a love letter to **Java 25**.  
I used Java a lot back in high school, and this year — with the release of Java 25 — I felt a wave of nostalgia.  
So I dedicated this project to trying out modern Java in a DSP context — filters, spectrograms, realtime audio —  
and it actually worked.

![screenshot placeholder](img.png)

## what happened

so I was reading about java 25's vector api at like 2am, and thought "wonder if this could do realtime audio" — spoiler: it can. started with a simple fft visualization, then added filters, then an eq, and before i knew it i had a whole dsp playground running purely in java. no jni, no native libs, just gradle and caffeine.

## what it actually does

- grabs audio from your mic
- runs it through some dsp stuff (fir filters, parametric eq)
- shows you a live spectrogram (those colorful frequency plots)
- lets you mess with eq sliders and watch the spectrum dance
- uses that nice viridis colormap because we're not barbarians

the whole thing runs at ~60fps on my laptop. not bad for "boring old java" right?

## the tech bits

if you care about the implementation:
- **dsp core**: handwritten filters, biquads, lock-free-ish ring buffers
- **fft**: jtransforms (still the goat for java fft)
- **gui**: javafx, which is somehow still alive and actually pretty good
- **java 25 stuff**: records, switch expressions, vector api experiments

the project structure is dead simple:
```
src/main/java/boring/ep4/
├── dsp/     # the mathy bits
└── gui/     # the clicky bits
```

## running it

needs jdk 25. then just:

```bash
./gradlew run
```

hit start, make some noise, watch the pretty colors. drag the eq sliders around. that's it.

## Why though

Back in high school, Java was the language I cut my teeth on.  
This year, with Java 25 dropping, I got nostalgic and wanted to see if I could still build  
something end-to-end in it — just like the old days.

Honestly? I also missed building things that just work locally.  
No cloud, no containers, no yaml configs. Just code that runs on your machine  
and does something you can see and hear.

And I was curious: could modern Java actually handle realtime DSP without falling over?  
Turns out it can — the JVM has gotten scary good at this stuff.


## what's next (maybe)

- save to wav (because why not)
- more eq bands (current one is lonely)
- different colormaps (some people like jet 🤷)
- pitch detection? formant analysis? who knows

## the boring series

this is episode 4. there were three others. they were also "boring":
- ep.1: make air wiggle with math
- ep.2: tws simulation what you hear
- ep.3: [redacted due to extreme boringness]

## dedication

to java 25 — you're old, you're verbose, everyone makes fun of you, but you still run half the internet and somehow got better with age. respect 🫡.

## license

mit. do whatever. break it, fix it, ship it to prod, i don't mind.

---

*built during a particularly boring weekend in september 2025*

*if you actually use this for something real, let me know. i'll be amazed.*