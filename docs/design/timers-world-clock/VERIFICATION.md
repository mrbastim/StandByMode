# Timers and world clock verification

Device: Realme XT, Android 13 / API 33, 1080×2340, density 420. Samsung Tab excluded at user request. Isolated debug application; main signed installation and its data retained.

## Automated checks

- 112 Android unit tests passed, including DST winter/summer and repeated local hour, fractional and negative differences, midnight/date rollover and Russian date.
- 13 release metadata/retry-script tests passed.
- lintDebug passed: zero errors; five existing resource/plural warnings remain.
- Isolated assembleDebug passed. PR does not change version properties; existing staged version bump retained locally and excluded.

## Real device checks

- World Clock: Tokyo (+6 h and next date), New Delhi (+2:30), New York (−8), Saint Petersburg (0 and long title).
- 24/12 hour, seconds on/off, Classic/Mono Light/Crimson Night; portrait/landscape, 100%/150% system font.
- World Clock Ambient removes seconds. Timer-widget Ambient hides control buttons; same timer state retained.
- Timer +/- one minute, start/pause/reset and stopwatch start/pause/reset exercised; paused values remained stable. Pomodoro visual/controls verified; phase-transition business logic covered by unit tests.
- Full-clock accessories: Pomodoro right, timer left with seconds, stopwatch right in light theme.
- Time and date form one centered block: UI bounds y=295…785, center y=540 on 1080px landscape screen. User approved final position.
- Narrow widgets: title/value/primary-control Y bounds match across timer and Pomodoro at 150% font. Timer adjustment row no longer shifts its ring upward. Touch targets observed at 126px = 48dp.

## Visual comparison

World Clock now uses equal centered columns rather than edge alignment, adds thin divider and signed zone difference, and uses Russian day-month order. Widgets reuse the existing full-clock ring and circular controls. Exact SVG geometry becomes proportional Compose layout; real device font rasterization and minimum touch targets intentionally differ from scaled SVG buttons.

Approved standalone references: [World Clock](world-clock-redesign.svg), [timer widget](timer-widget-redesign.svg).

![World Clock](after/world-tokyo.png)
![Timer and Pomodoro widgets](after/widgets-landscape.png)
![Centered clock block](after/clock-pomodoro-right.png)
![Narrow widgets at 150% font](after/widgets-portrait-large-font.png)

## Limits

DST verified with deterministic tests, without changing device date/time. EN/TR use Android localized date patterns; manual device locale remained Russian. No TalkBack session or tablet verification. No merge or release performed.
