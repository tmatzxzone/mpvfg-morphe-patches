<div align="center">

# mpvfg-morphe-patches

Morphe patches for adding **[MEMC-Vulkan Frame Generation](https://github.com/LaZZy-Bear/mpvFG)** support (and related fixes) to **[mpvRx](https://github.com/Riteshp2001/mpvRx)**.

[![Add to Morphe](.github/assets/add-to-morphe.svg)](https://morphe.software/add-source?github=tmatzxzone/mpvfg-morphe-patches)

</div>

---

## Patches

> 

### `mpvRx`

| Patch | Description |
| :--- | :--- |
| **Frame Generation** (`FrameGenerationPatch`) | Integrates MEMC-Vulkan frame generation initialization and hooks (`LsfgAutoInit`) into mpvRx. |
| **Native Vulkan Layer** (`NativeVulkanLayerPatch`) | Bundles and wires the `arm64-v8a` native Vulkan layer libraries (`libVkLayer_lsfg.so`, `libvkshim.so`). |
| **P010 Fix** (`P010FixPatch`) | Applies compatibility fixes for P010 video pixel format handling. |
| **Rename App** (`RenameAppPatch`) | Renames the patched application so it can be identified separately from the original app. |
| **Settings Resources** (`SettingsResourcePatch`) | Adds frame generation settings UI (`FgSettingsActivity`) and required resources. |

---
