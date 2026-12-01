# Timers and world clock — approved design

Approved SVG references are in docs/design/timers-world-clock/.

World Clock: equal centered columns, proportional spacing and typography, thin central divider. Use one Instant for both zones and actual offsets at that Instant; show signed hour/minute difference, including DST and fractional zones. Localize date ordering using Android locale skeletons (Russian: d MMMM, EEE). Respect seconds, date, 12/24 hour, typography, theme and Ambient.

Timer widgets: use existing full-clock progress ring, uppercase phase title, tabular digits and circular controls. Fit to available area; retain >=48dp targets and wrapping controls. Keep LocalTimerStore and all session actions unchanged. Existing full-clock accessory stays supported on either side.

Approach: share clock data/formatting and world-time column between full page and widget; reuse timer controls and ring drawing. Separate bespoke widget artwork would drift from existing clock tool UI.

Scope: timer and world-clock UI changes.

Center the time and date as one block in the clock area; remove the previous vertical translation.

Large-font/narrow-widget correction: reserve the same title, ring and controls slots across modes. Timer adjustment row must not shift its ring above Pomodoro; align primary controls to the bottom of their common slot.
