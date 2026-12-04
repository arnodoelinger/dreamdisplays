# Dream Displays rendering system

Once per frame the loader hook calls `ScreenRenderer.render(camera, target)`. Steps 1–4 run per display,
5–6 once per frame.

## Steps

1. Visibility. Frustum test checks the camera's view cone, occlusion test hides displays whose terrain
   sections the renderer culled. A hidden display is neither drawn nor uploaded
2. Texture upload. The latest frame goes to the GPU: RGBA into one texture, or I420 into three planes for
   the YUV shader. Under shader packs the planes are converted to RGBA by a small GL pass first
3. Surface. Quads, placement, etc.
4. Layers. We draw the display's layers (background, overlays, etc.) into the quad batch. Each layer can
   have its own render type (e.g. for better shader support) and other properties
5. Batching. Quads are grouped by render type and we make a draw call for each batch. See display pipelines
6. Drawing a display

## Shaders

With a shader pack, `UnshadedDisplayPass` draws the displays a second time over the finished frame. It's
a hack to solve problems with shader passes and layers. It's not perfect, but it works.
