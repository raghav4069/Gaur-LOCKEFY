# GAUR LOCKIFY — 100-feature roadmap

This file is a product roadmap, not a claim that all 100 items are already implemented. Items marked **Implemented foundation** are present in the current starter app; most entries remain planned and require implementation and device testing. LOCKIFY is a customization companion and app-level PIN gate, not a replacement for Android/Samsung Keyguard.

## Lock-screen editor

1. Drag-and-drop clock placement — **Planned**.
2. Independent date placement — **Planned**.
3. Custom clock size — **Planned**.
4. Custom clock weight — **Planned**.
5. Clock alignment presets — **Planned**.
6. Multiple clock styles — **Planned**.
7. 12-hour and 24-hour formats — **Planned**.
8. Custom date formats — **Planned**.
9. Custom font selection — **Planned**.
10. Per-element opacity controls — **Planned**.

## Themes and appearance

11. Theme gallery on first launch — **Implemented foundation**.
12. Live theme previews — **Planned**.
13. AMOLED pure-black theme — **Implemented foundation**.
14. Arctic glass theme — **Implemented foundation**.
15. Midnight violet theme — **Implemented foundation**.
16. Silver monochrome theme — **Implemented foundation**.
17. Custom accent colors — **Planned**.
18. Gradient background editor — **Planned**.
19. Blur intensity controls — **Planned**.
20. Per-theme typography — **Planned**.

## Wallpaper

21. Choose wallpaper from gallery — **Planned**.
22. Crop and reposition wallpaper — **Planned**.
23. Blur wallpaper option — **Planned**.
24. Dim wallpaper for night use — **Planned**.
25. Wallpaper color sampling — **Planned**.
26. Per-design wallpaper storage — **Planned**.
27. Parallax wallpaper preview — **Planned**.
28. Solid-color backgrounds — **Planned**.
29. Gradient wallpapers — **Planned**.
30. Wallpaper reset and restore — **Planned**.

## Widgets and information

31. Battery percentage widget — **Planned**.
32. Charging state preview — **Planned**.
33. Weather widget integration — **Planned**.
34. Calendar event widget — **Planned**.
35. Next alarm widget — **Planned**.
36. Music metadata widget — **Planned**.
37. Media playback controls — **Planned**.
38. Notification preview cards — **Planned**.
39. Date and weekday widget — **Planned**.
40. Device status preview — **Planned**.

## Always-on display

41. Minimal AMOLED clock preset — **Planned**.
42. AOD brightness control — **Planned**.
43. AOD clock movement schedule — **Planned**.
44. AOD burn-in safety guidance — **Planned**.
45. AOD battery estimate display — **Planned**.
46. AOD notification dot preview — **Planned**.
47. AOD animation presets — **Planned**.
48. AOD screen timeout guidance — **Planned**.
49. AOD tap-to-preview — **Planned**.
50. AOD preview simulator — **Planned**.

## Gestures and interaction

51. Double-tap preview interaction — **Planned**.
52. Swipe gesture preview — **Planned**.
53. Long-press design switcher — **Planned**.
54. Pinch-to-resize editor preview — **Planned**.
55. Snap-to-grid placement — **Planned**.
56. Alignment guides — **Planned**.
57. Undo last edit — **Planned**.
58. Redo last edit — **Planned**.
59. Reset element position — **Planned**.
60. Gesture sensitivity setting — **Planned**.

## Design management

61. Save multiple designs — **Implemented foundation**.
62. Rename saved designs — **Planned**.
63. Duplicate a design — **Planned**.
64. Delete a design — **Planned**.
65. Set default preview design — **Planned**.
66. Import design backup — **Planned**.
67. Export design backup — **Planned**.
68. Design thumbnails — **Planned**.
69. Design sorting — **Planned**.
70. Recently edited designs — **Planned**.

## Security and privacy

71. App-level PIN gate — **Implemented foundation**.
72. PIN confirmation during setup — **Implemented foundation**.
73. Salted PIN hash storage — **Implemented foundation**.
74. Accessibility permission explainer — **Implemented foundation**.
75. One-tap open Accessibility settings — **Implemented foundation**.
76. No screen-text collection by accessibility service — **Implemented foundation**.
77. No PIN capture by accessibility service — **Implemented foundation**.
78. Native Android lock security reminder — **Implemented foundation**.
79. Privacy policy screen — **Planned**.
80. Security status checklist — **Planned**.

## Reliability and accessibility

81. Restore last selected theme — **Planned**.
82. Persist editor preferences — **Planned**.
83. Large-text layout support — **Planned**.
84. High-contrast theme option — **Planned**.
85. Reduced-motion option — **Planned**.
86. TalkBack-friendly labels — **Planned**.
87. Touch target sizing — **Planned**.
88. Screen rotation handling — **Planned**.
89. Graceful permission-denied state — **Planned**.
90. App restart returns to PIN gate — **Planned**.

## Quality and release

91. Build verification workflow — **Implemented foundation**.
92. Debug APK artifact publishing — **Implemented foundation**.
93. Version display — **Planned**.
94. About LOCKIFY screen — **Planned**.
95. Open-source license notice — **Planned**.
96. Crash-safe preference defaults — **Planned**.
97. Theme fallback for unknown IDs — **Planned**.
98. Empty design-state handling — **Planned**.
99. Release checklist — **Planned**.
100. Device compatibility notes — **Planned**.

## Security boundary

Android 10 and later restrict background activity launches and third-party access to the system lock screen. LOCKIFY cannot guarantee an immediate full-screen launch after reboot, prevent access through emergency/system flows, or replace the device PIN, password, or fingerprint. Keep Samsung's secure lock enabled. The Accessibility service is optional, listens only for window-state-change events, and is configured with `canRetrieveWindowContent=false`; it does not inspect text or interact with Keyguard.
