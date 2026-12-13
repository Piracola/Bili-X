# Telegram / NagramX ThanosEffect port

The video-dismissal particle renderer uses the upstream GLES3 transform-feedback
implementation, replacing Bili X's former GLES2 approximation. Sources were
checked on 2026-10-01 and pinned to these revisions:

- [NagramX `2db685af00a4352c877ecf96474cbf0494284715`](https://github.com/risin42/NagramX/tree/2db685af00a4352c877ecf96474cbf0494284715), `dev`.
- [Telegram `f2908b14133bbffbf7ab04f641ecb5bfaf533242`](https://github.com/DrKLO/Telegram/tree/f2908b14133bbffbf7ab04f641ecb5bfaf533242), `master`.

The two upstream `thanos_vertex.glsl` and `thanos_fragment.glsl` files are
byte-identical. Bili X includes them unchanged in `app/src/main/res/raw/`.
Rendering and particle-grid code is ported from
[`ThanosEffect.java`](https://github.com/risin42/NagramX/blob/2db685af00a4352c877ecf96474cbf0494284715/TMessagesProj/src/main/java/org/telegram/ui/Components/ThanosEffect.java).
Upstream code is credited to Telegram and the NagramX contributors; the imported
shaders and port are distributed under GPL, consistent with this repository's
[GPL-3.0 license](../LICENSE). See upstream
[NagramX license](https://github.com/risin42/NagramX/blob/2db685af00a4352c877ecf96474cbf0494284715/LICENSE)
and [Telegram license](https://github.com/DrKLO/Telegram/blob/f2908b14133bbffbf7ab04f641ecb5bfaf533242/LICENSE).

## Snapshot boundary

A Compose GraphicsLayer isolates the card from the window and action sheet. The
now-playing bar needs PixelCopy instead, because a new offscreen draw would
replay the live blur and rotating cover. Keep the destination alive until the
copy callback, even after cancellation. Hiding the source before the first
TextureView frame causes a visible gap.
