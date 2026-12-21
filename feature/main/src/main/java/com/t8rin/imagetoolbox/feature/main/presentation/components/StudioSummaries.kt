/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.t8rin.imagetoolbox.feature.main.presentation.components

import androidx.annotation.StringRes
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen

@StringRes
internal fun Screen.studioSummary(): Int = when (title) {
    R.string.single_edit -> R.string.studio_summary_single_edit
    R.string.resize_and_convert -> R.string.studio_summary_resize_and_convert
    R.string.format_conversion -> R.string.studio_summary_format_conversion
    R.string.crop -> R.string.studio_summary_crop
    R.string.image_cutting -> R.string.studio_summary_image_cutting
    R.string.by_bytes_resize -> R.string.studio_summary_by_bytes_resize
    R.string.limits_resize -> R.string.studio_summary_limits_resize
    R.string.edit_exif_screen -> R.string.studio_summary_edit_exif_screen
    R.string.delete_exif -> R.string.studio_summary_delete_exif
    R.string.filter -> R.string.studio_summary_filter
    R.string.draw -> R.string.studio_summary_draw
    R.string.background_remover -> R.string.studio_summary_background_remover
    R.string.markup_layers -> R.string.studio_summary_markup_layers
    R.string.ai_tools -> R.string.studio_summary_ai_tools
    R.string.tone_curves -> R.string.studio_summary_tone_curves
    R.string.collage_maker -> R.string.studio_summary_collage_maker
    R.string.image_stitching -> R.string.studio_summary_image_stitching
    R.string.image_stacking -> R.string.studio_summary_image_stacking
    R.string.image_splitting -> R.string.studio_summary_image_splitting
    R.string.watermarking -> R.string.studio_summary_watermarking
    R.string.gradient_maker -> R.string.studio_summary_gradient_maker
    R.string.shader_studio -> R.string.studio_summary_shader_studio
    R.string.noise_generation -> R.string.studio_summary_noise_generation
    R.string.texture_generation -> R.string.studio_summary_texture_generation
    R.string.pick_color -> R.string.studio_summary_pick_color
    R.string.recognize_text -> R.string.studio_summary_recognize_text
    R.string.compare -> R.string.studio_summary_compare
    R.string.gallery_picker -> R.string.studio_summary_gallery_picker
    R.string.image_preview -> R.string.studio_summary_image_preview
    R.string.wallpapers_export -> R.string.studio_summary_wallpapers_export
    R.string.base_64_tools -> R.string.studio_summary_base_64_tools
    R.string.images_to_svg -> R.string.studio_summary_images_to_svg
    R.string.palette_tools -> R.string.studio_summary_palette_tools
    R.string.load_image_from_net -> R.string.studio_summary_load_image_from_net
    R.string.pdf_tools -> R.string.studio_summary_pdf_tools
    R.string.document_scanner -> R.string.studio_summary_document_scanner
    R.string.qr_code -> R.string.studio_summary_qr_code
    R.string.color_tools -> R.string.studio_summary_color_tools
    R.string.color_library -> R.string.studio_summary_color_library
    R.string.gif_tools -> R.string.studio_summary_gif_tools
    R.string.cipher -> R.string.studio_summary_cipher
    R.string.checksum_tools -> R.string.studio_summary_checksum_tools
    R.string.archive_tools -> R.string.studio_summary_archive_tools
    R.string.ascii_art -> R.string.studio_summary_ascii_art
    R.string.jxl_tools -> R.string.studio_summary_jxl_tools
    R.string.apng_tools -> R.string.studio_summary_apng_tools
    R.string.webp_tools -> R.string.studio_summary_webp_tools
    R.string.audio_cover_extractor -> R.string.studio_summary_audio_cover_extractor
    R.string.emoji_kitchen -> R.string.studio_summary_emoji_kitchen
    R.string.svg_tools -> R.string.studio_summary_svg_tools
    R.string.tiff_tools -> R.string.studio_summary_tiff_tools
    R.string.arcade_games -> R.string.studio_summary_arcade_games
    R.string.images_to_pdf -> R.string.studio_summary_images_to_pdf
    R.string.batch_rename -> R.string.studio_summary_batch_rename
    R.string.photomosaic -> R.string.studio_summary_photomosaic
    R.string.multi_frame_fusion -> R.string.studio_summary_multi_frame_fusion
    R.string.code_preview_generator -> R.string.studio_summary_code_preview_generator
    R.string.fractal_generation -> R.string.studio_summary_fractal_generation
    R.string.compression_lab -> R.string.studio_summary_compression_lab
    R.string.duplicate_finder -> R.string.studio_summary_duplicate_finder
    R.string.screenshot_framing -> R.string.studio_summary_screenshot_framing
    R.string.preview_pdf -> R.string.studio_summary_preview_pdf
    R.string.pdf_to_images -> R.string.studio_summary_pdf_to_images
    R.string.merge_pdf -> R.string.studio_summary_merge_pdf
    R.string.split_pdf -> R.string.studio_summary_split_pdf
    R.string.remove_pages_pdf -> R.string.studio_summary_remove_pages_pdf
    R.string.rotate_pdf -> R.string.studio_summary_rotate_pdf
    R.string.rearrange_pdf -> R.string.studio_summary_rearrange_pdf
    R.string.page_numbers -> R.string.studio_summary_page_numbers
    R.string.watermark_pdf -> R.string.studio_summary_watermark_pdf
    R.string.signature -> R.string.studio_summary_signature
    R.string.compress_pdf -> R.string.studio_summary_compress_pdf
    R.string.remove_annotations -> R.string.studio_summary_remove_annotations
    R.string.flatten_pdf -> R.string.studio_summary_flatten_pdf
    R.string.print_pdf -> R.string.studio_summary_print_pdf
    R.string.grayscale -> R.string.studio_summary_grayscale
    R.string.repair_pdf -> R.string.studio_summary_repair_pdf
    R.string.protect_pdf -> R.string.studio_summary_protect_pdf
    R.string.unlock_pdf -> R.string.studio_summary_unlock_pdf
    R.string.pdf_dark_mode -> R.string.studio_summary_pdf_dark_mode
    R.string.metadata -> R.string.studio_summary_metadata
    R.string.extract_images -> R.string.studio_summary_extract_images
    R.string.pdf_to_text -> R.string.studio_summary_pdf_to_text
    R.string.zip_pdf -> R.string.studio_summary_zip_pdf
    R.string.pdf_contact_sheet -> R.string.studio_summary_pdf_contact_sheet
    R.string.palette_pdf -> R.string.studio_summary_palette_pdf
    R.string.compare_pdf -> R.string.studio_summary_compare_pdf
    R.string.resize_pdf_pages -> R.string.studio_summary_resize_pdf_pages
    R.string.sanitize_pdf -> R.string.studio_summary_sanitize_pdf
    else -> subtitle
}
