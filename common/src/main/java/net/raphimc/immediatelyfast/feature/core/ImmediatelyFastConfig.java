/*
 * This file is part of ImmediatelyFast - https://github.com/RaphiMC/ImmediatelyFast
 * Copyright (C) 2023-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.raphimc.immediatelyfast.feature.core;

public class ImmediatelyFastConfig {

    // Regular config values
    private String REGULAR_INFO = "----- Regular config values below -----";
    public boolean enhanced_batching = true;
    public boolean font_atlas_resizing = true;
    public int font_atlas_size = 1024;
    public boolean map_atlas_generation = true;
    public int map_atlas_size = 2048;
    public boolean skip_text_translucency_sorting = true;
    public boolean fast_text_lookup = true;
    public boolean avoid_redundant_framebuffer_switching = true;
    public boolean fix_slow_buffer_upload_on_apple_gpu = true;
    public boolean batch_animated_item_updates = true;
    public boolean fast_gui_layer_lookup = true;
    public boolean adaptive_unfocused_fps_limit = true;
    public int unfocused_fps_limit = 15;
    public boolean fast_text_width_cache = true;
    public int text_width_cache_size = 4096;
    public boolean telemetry_debug_overlay = true;
    public int telemetry_spike_threshold_ms = 33;
    public boolean fast_bidi_bypass = true;

    // Experimental config values
    private String EXPERIMENTAL_INFO = "----- Experimental config values below (Rendering glitches may occur) -----";
    public boolean experimental_disable_resource_pack_conflict_handling = false;
    public boolean experimental_sign_text_buffering = false;
    public int experimental_sign_atlas_size = 4096;

    // Debug config values
    private String DEBUG_INFO = "----- Debug only config values below (Do not touch) -----";
    public boolean debug_only_and_not_recommended_disable_mod_conflict_handling = false;
    public boolean debug_only_and_not_recommended_disable_hardware_conflict_handling = false;
    public boolean debug_only_print_additional_error_information = false;

    public boolean getBoolean(final String key, final boolean defaultValue) {
        return switch (key) {
            case "enhanced_batching" -> this.enhanced_batching;
            case "font_atlas_resizing" -> this.font_atlas_resizing;
            case "map_atlas_generation" -> this.map_atlas_generation;
            case "skip_text_translucency_sorting" -> this.skip_text_translucency_sorting;
            case "fast_text_lookup" -> this.fast_text_lookup;
            case "avoid_redundant_framebuffer_switching" -> this.avoid_redundant_framebuffer_switching;
            case "fix_slow_buffer_upload_on_apple_gpu" -> this.fix_slow_buffer_upload_on_apple_gpu;
            case "batch_animated_item_updates" -> this.batch_animated_item_updates;
            case "fast_gui_layer_lookup" -> this.fast_gui_layer_lookup;
            case "adaptive_unfocused_fps_limit" -> this.adaptive_unfocused_fps_limit;
            case "fast_text_width_cache" -> this.fast_text_width_cache;
            case "telemetry_debug_overlay" -> this.telemetry_debug_overlay;
            case "fast_bidi_bypass" -> this.fast_bidi_bypass;
            case "experimental_disable_resource_pack_conflict_handling" -> this.experimental_disable_resource_pack_conflict_handling;
            case "experimental_sign_text_buffering" -> this.experimental_sign_text_buffering;
            case "debug_only_and_not_recommended_disable_mod_conflict_handling" -> this.debug_only_and_not_recommended_disable_mod_conflict_handling;
            case "debug_only_and_not_recommended_disable_hardware_conflict_handling" -> this.debug_only_and_not_recommended_disable_hardware_conflict_handling;
            case "debug_only_print_additional_error_information" -> this.debug_only_print_additional_error_information;
            default -> defaultValue;
        };
    }

    public int getInt(final String key, final int defaultValue) {
        return switch (key) {
            case "font_atlas_size" -> this.font_atlas_size;
            case "map_atlas_size" -> this.map_atlas_size;
            case "experimental_sign_atlas_size" -> this.experimental_sign_atlas_size;
            case "unfocused_fps_limit" -> this.unfocused_fps_limit;
            case "text_width_cache_size" -> this.text_width_cache_size;
            case "telemetry_spike_threshold_ms" -> this.telemetry_spike_threshold_ms;
            default -> defaultValue;
        };
    }

    public long getLong(final String key, final long defaultValue) {
        return defaultValue;
    }

    public String getString(final String key, final String defaultValue) {
        return defaultValue;
    }

}
