package com.example.nymphes.nymphes

/** The four modulation sources of the Nymphes' mod matrix. [cc30] is the value of MIDI CC 30 that selects it. */
enum class ModSource(val label: String, val short: String, val cc30: Int) {
    LFO2("LFO2", "L2", 0), WHEEL("WHEEL", "WH", 1), VELOCITY("VEL", "VEL", 2), AFTERTOUCH("AFT", "AFT", 3);

    companion object {
        fun fromCc30(v: Int) = entries.firstOrNull { it.cc30 == v }
    }
}

/**
 * One of the 235 values that make up a Nymphes preset.
 *
 * [name] is the name used in preset .txt files ("osc.wave.value", "lpf.cutoff.lfo2", ...), [cc] the MIDI CC that
 * sets it (mod matrix amounts share one CC per target and are told apart by the mod source selected with CC 30),
 * [path] where it lives in the preset's protobuf message. Float values run 0.0..127.0 in the UI and .txt files and
 * are stored as 0.0..1.0 in the preset.
 *
 * The table is generated from NymphesPreset._preset_params_map in nymphes-osc (MIT, Scott Lumsden), with one fix:
 * there lfo2.wave/delay/fade.value point at LFO1's fields (main.lfo_*); here they point at LFO2's own fields
 * (lfo_2.lfo_*), next to lfo2.rate.value which nymphes-osc already maps to lfo_2.lfo_rate.
 */
class Param(
    val name: String,
    val cc: Int?,
    val mod: ModSource?,
    val path: String,
    val isFloat: Boolean,
    val min: Int,
    val max: Int,
) {
    /** "osc.wave" for "osc.wave.lfo2". */
    val base: String get() = name.substringBeforeLast('.')
    override fun toString() = name
}

private fun P(name: String, cc: Int?, mod: ModSource?, path: String, isFloat: Boolean, min: Int, max: Int) =
    Param(name, cc, mod, path, isFloat, min, max)

object Params {
    /** All parameters, in the order of the preset .txt files. */
    val all: List<Param> = listOf(
        P("osc.wave.value", 70, null, "main.wave", true, 0, 127),
        P("osc.wave.lfo2", 31, ModSource.LFO2, "lfo_2.wave", true, 0, 127),
        P("osc.wave.mod_wheel", 31, ModSource.WHEEL, "mod_w.wave", true, 0, 127),
        P("osc.wave.velocity", 31, ModSource.VELOCITY, "velo.wave", true, 0, 127),
        P("osc.wave.aftertouch", 31, ModSource.AFTERTOUCH, "after.wave", true, 0, 127),
        P("osc.pulsewidth.value", 12, null, "main.pw", true, 0, 127),
        P("osc.pulsewidth.lfo2", 36, ModSource.LFO2, "lfo_2.pw", true, 0, 127),
        P("osc.pulsewidth.mod_wheel", 36, ModSource.WHEEL, "mod_w.pw", true, 0, 127),
        P("osc.pulsewidth.velocity", 36, ModSource.VELOCITY, "velo.pw", true, 0, 127),
        P("osc.pulsewidth.aftertouch", 36, ModSource.AFTERTOUCH, "after.pw", true, 0, 127),
        P("osc.voice_mode.value", 17, null, "voice_mode", false, 0, 5),
        P("osc.legato.value", 68, null, "legato", false, 0, 127),
        P("mix.osc.value", 9, null, "main.lvl", true, 0, 127),
        P("mix.osc.lfo2", 32, ModSource.LFO2, "lfo_2.lvl", true, 0, 127),
        P("mix.osc.mod_wheel", 32, ModSource.WHEEL, "mod_w.lvl", true, 0, 127),
        P("mix.osc.velocity", 32, ModSource.VELOCITY, "velo.lvl", true, 0, 127),
        P("mix.osc.aftertouch", 32, ModSource.AFTERTOUCH, "after.lvl", true, 0, 127),
        P("mix.sub.value", 10, null, "main.sub", true, 0, 127),
        P("mix.sub.lfo2", 33, ModSource.LFO2, "lfo_2.sub", true, 0, 127),
        P("mix.sub.mod_wheel", 33, ModSource.WHEEL, "mod_w.sub", true, 0, 127),
        P("mix.sub.velocity", 33, ModSource.VELOCITY, "velo.sub", true, 0, 127),
        P("mix.sub.aftertouch", 33, ModSource.AFTERTOUCH, "after.sub", true, 0, 127),
        P("mix.noise.value", 11, null, "main.noise", true, 0, 127),
        P("mix.noise.lfo2", 34, ModSource.LFO2, "lfo_2.noise", true, 0, 127),
        P("mix.noise.mod_wheel", 34, ModSource.WHEEL, "mod_w.noise", true, 0, 127),
        P("mix.noise.velocity", 34, ModSource.VELOCITY, "velo.noise", true, 0, 127),
        P("mix.noise.aftertouch", 34, ModSource.AFTERTOUCH, "after.noise", true, 0, 127),
        P("mix.level.value", 7, null, "amp_level", true, 0, 127),
        P("pitch.glide.value", 5, null, "main.glide", true, 0, 127),
        P("pitch.glide.lfo2", 37, ModSource.LFO2, "lfo_2.glide", true, 0, 127),
        P("pitch.glide.mod_wheel", 37, ModSource.WHEEL, "mod_w.glide", true, 0, 127),
        P("pitch.glide.velocity", 37, ModSource.VELOCITY, "velo.glide", true, 0, 127),
        P("pitch.glide.aftertouch", 37, ModSource.AFTERTOUCH, "after.glide", true, 0, 127),
        P("pitch.detune.value", 15, null, "main.dtune", true, 0, 127),
        P("pitch.detune.lfo2", 39, ModSource.LFO2, "lfo_2.dtune", true, 0, 127),
        P("pitch.detune.mod_wheel", 39, ModSource.WHEEL, "mod_w.dtune", true, 0, 127),
        P("pitch.detune.velocity", 39, ModSource.VELOCITY, "velo.dtune", true, 0, 127),
        P("pitch.detune.aftertouch", 39, ModSource.AFTERTOUCH, "after.dtune", true, 0, 127),
        P("pitch.chord.value", 16, null, "main.chord", true, 0, 127),
        P("pitch.chord.lfo2", 40, ModSource.LFO2, "lfo_2.chord", true, 0, 127),
        P("pitch.chord.mod_wheel", 40, ModSource.WHEEL, "mod_w.chord", true, 0, 127),
        P("pitch.chord.velocity", 40, ModSource.VELOCITY, "velo.chord", true, 0, 127),
        P("pitch.chord.aftertouch", 40, ModSource.AFTERTOUCH, "after.chord", true, 0, 127),
        P("pitch.eg.value", 14, null, "main.osc_eg", true, 0, 127),
        P("pitch.eg.lfo2", 41, ModSource.LFO2, "lfo_2.osc_eg", true, 0, 127),
        P("pitch.eg.mod_wheel", 41, ModSource.WHEEL, "mod_w.osc_eg", true, 0, 127),
        P("pitch.eg.velocity", 41, ModSource.VELOCITY, "velo.osc_eg", true, 0, 127),
        P("pitch.eg.aftertouch", 41, ModSource.AFTERTOUCH, "after.osc_eg", true, 0, 127),
        P("pitch.lfo1.value", 13, null, "main.osc_lfo", true, 0, 127),
        P("pitch.lfo1.lfo2", 35, ModSource.LFO2, "lfo_2.osc_lfo", true, 0, 127),
        P("pitch.lfo1.mod_wheel", 35, ModSource.WHEEL, "mod_w.osc_lfo", true, 0, 127),
        P("pitch.lfo1.velocity", 35, ModSource.VELOCITY, "velo.osc_lfo", true, 0, 127),
        P("pitch.lfo1.aftertouch", 35, ModSource.AFTERTOUCH, "after.osc_lfo", true, 0, 127),
        P("lpf.cutoff.value", 74, null, "main.cut", true, 0, 127),
        P("lpf.cutoff.lfo2", 42, ModSource.LFO2, "lfo_2.cut", true, 0, 127),
        P("lpf.cutoff.mod_wheel", 42, ModSource.WHEEL, "mod_w.cut", true, 0, 127),
        P("lpf.cutoff.velocity", 42, ModSource.VELOCITY, "velo.cut", true, 0, 127),
        P("lpf.cutoff.aftertouch", 42, ModSource.AFTERTOUCH, "after.cut", true, 0, 127),
        P("lpf.resonance.value", 71, null, "main.reson", true, 0, 127),
        P("lpf.resonance.lfo2", 43, ModSource.LFO2, "lfo_2.reson", true, 0, 127),
        P("lpf.resonance.mod_wheel", 43, ModSource.WHEEL, "mod_w.reson", true, 0, 127),
        P("lpf.resonance.velocity", 43, ModSource.VELOCITY, "velo.reson", true, 0, 127),
        P("lpf.resonance.aftertouch", 43, ModSource.AFTERTOUCH, "after.reson", true, 0, 127),
        P("lpf.tracking.value", 4, null, "main.track", true, 0, 127),
        P("lpf.tracking.lfo2", 46, ModSource.LFO2, "lfo_2.track", true, 0, 127),
        P("lpf.tracking.mod_wheel", 46, ModSource.WHEEL, "mod_w.track", true, 0, 127),
        P("lpf.tracking.velocity", 46, ModSource.VELOCITY, "velo.track", true, 0, 127),
        P("lpf.tracking.aftertouch", 46, ModSource.AFTERTOUCH, "after.track", true, 0, 127),
        P("lpf.eg.value", 3, null, "main.cut_eg", true, 0, 127),
        P("lpf.eg.lfo2", 44, ModSource.LFO2, "lfo_2.cut_eg", true, 0, 127),
        P("lpf.eg.mod_wheel", 44, ModSource.WHEEL, "mod_w.cut_eg", true, 0, 127),
        P("lpf.eg.velocity", 44, ModSource.VELOCITY, "velo.cut_eg", true, 0, 127),
        P("lpf.eg.aftertouch", 44, ModSource.AFTERTOUCH, "after.cut_eg", true, 0, 127),
        P("lpf.lfo1.value", 8, null, "main.cut_lfo", true, 0, 127),
        P("lpf.lfo1.lfo2", 47, ModSource.LFO2, "lfo_2.cut_lfo", true, 0, 127),
        P("lpf.lfo1.mod_wheel", 47, ModSource.WHEEL, "mod_w.cut_lfo", true, 0, 127),
        P("lpf.lfo1.velocity", 47, ModSource.VELOCITY, "velo.cut_lfo", true, 0, 127),
        P("lpf.lfo1.aftertouch", 47, ModSource.AFTERTOUCH, "after.cut_lfo", true, 0, 127),
        P("hpf.cutoff.value", 81, null, "main.hpf", true, 0, 127),
        P("hpf.cutoff.lfo2", 45, ModSource.LFO2, "lfo_2.hpf", true, 0, 127),
        P("hpf.cutoff.mod_wheel", 45, ModSource.WHEEL, "mod_w.hpf", true, 0, 127),
        P("hpf.cutoff.velocity", 45, ModSource.VELOCITY, "velo.hpf", true, 0, 127),
        P("hpf.cutoff.aftertouch", 45, ModSource.AFTERTOUCH, "after.hpf", true, 0, 127),
        P("filter_eg.attack.value", 79, null, "main.a1", true, 0, 127),
        P("filter_eg.attack.lfo2", 48, ModSource.LFO2, "lfo_2.a1", true, 0, 127),
        P("filter_eg.attack.mod_wheel", 48, ModSource.WHEEL, "mod_w.a1", true, 0, 127),
        P("filter_eg.attack.velocity", 48, ModSource.VELOCITY, "velo.a1", true, 0, 127),
        P("filter_eg.attack.aftertouch", 48, ModSource.AFTERTOUCH, "after.a1", true, 0, 127),
        P("filter_eg.decay.value", 80, null, "main.d1", true, 0, 127),
        P("filter_eg.decay.lfo2", 49, ModSource.LFO2, "lfo_2.d1", true, 0, 127),
        P("filter_eg.decay.mod_wheel", 49, ModSource.WHEEL, "mod_w.d1", true, 0, 127),
        P("filter_eg.decay.velocity", 49, ModSource.VELOCITY, "velo.d1", true, 0, 127),
        P("filter_eg.decay.aftertouch", 49, ModSource.AFTERTOUCH, "after.d1", true, 0, 127),
        P("filter_eg.sustain.value", 82, null, "main.s1", true, 0, 127),
        P("filter_eg.sustain.lfo2", 50, ModSource.LFO2, "lfo_2.s1", true, 0, 127),
        P("filter_eg.sustain.mod_wheel", 50, ModSource.WHEEL, "mod_w.s1", true, 0, 127),
        P("filter_eg.sustain.velocity", 50, ModSource.VELOCITY, "velo.s1", true, 0, 127),
        P("filter_eg.sustain.aftertouch", 50, ModSource.AFTERTOUCH, "after.s1", true, 0, 127),
        P("filter_eg.release.value", 83, null, "main.r1", true, 0, 127),
        P("filter_eg.release.lfo2", 51, ModSource.LFO2, "lfo_2.r1", true, 0, 127),
        P("filter_eg.release.mod_wheel", 51, ModSource.WHEEL, "mod_w.r1", true, 0, 127),
        P("filter_eg.release.velocity", 51, ModSource.VELOCITY, "velo.r1", true, 0, 127),
        P("filter_eg.release.aftertouch", 51, ModSource.AFTERTOUCH, "after.r1", true, 0, 127),
        P("amp_eg.attack.value", 73, null, "main.a2", true, 0, 127),
        P("amp_eg.attack.lfo2", 52, ModSource.LFO2, "lfo_2.a2", true, 0, 127),
        P("amp_eg.attack.mod_wheel", 52, ModSource.WHEEL, "mod_w.a2", true, 0, 127),
        P("amp_eg.attack.velocity", 52, ModSource.VELOCITY, "velo.a2", true, 0, 127),
        P("amp_eg.attack.aftertouch", 52, ModSource.AFTERTOUCH, "after.a2", true, 0, 127),
        P("amp_eg.decay.value", 84, null, "main.d2", true, 0, 127),
        P("amp_eg.decay.lfo2", 53, ModSource.LFO2, "lfo_2.d2", true, 0, 127),
        P("amp_eg.decay.mod_wheel", 53, ModSource.WHEEL, "mod_w.d2", true, 0, 127),
        P("amp_eg.decay.velocity", 53, ModSource.VELOCITY, "velo.d2", true, 0, 127),
        P("amp_eg.decay.aftertouch", 53, ModSource.AFTERTOUCH, "after.d2", true, 0, 127),
        P("amp_eg.sustain.value", 85, null, "main.s2", true, 0, 127),
        P("amp_eg.sustain.lfo2", 54, ModSource.LFO2, "lfo_2.s2", true, 0, 127),
        P("amp_eg.sustain.mod_wheel", 54, ModSource.WHEEL, "mod_w.s2", true, 0, 127),
        P("amp_eg.sustain.velocity", 54, ModSource.VELOCITY, "velo.s2", true, 0, 127),
        P("amp_eg.sustain.aftertouch", 54, ModSource.AFTERTOUCH, "after.s2", true, 0, 127),
        P("amp_eg.release.value", 72, null, "main.r2", true, 0, 127),
        P("amp_eg.release.lfo2", 55, ModSource.LFO2, "lfo_2.r2", true, 0, 127),
        P("amp_eg.release.mod_wheel", 55, ModSource.WHEEL, "mod_w.r2", true, 0, 127),
        P("amp_eg.release.velocity", 55, ModSource.VELOCITY, "velo.r2", true, 0, 127),
        P("amp_eg.release.aftertouch", 55, ModSource.AFTERTOUCH, "after.r2", true, 0, 127),
        P("lfo1.rate.value", 18, null, "main.lfo_rate", true, 0, 127),
        P("lfo1.rate.lfo2", 56, ModSource.LFO2, "extra_lfo_2.lfo_1_rate", true, 0, 127),
        P("lfo1.rate.mod_wheel", 56, ModSource.WHEEL, "mod_w.lfo_rate", true, 0, 127),
        P("lfo1.rate.velocity", 56, ModSource.VELOCITY, "velo.lfo_rate", true, 0, 127),
        P("lfo1.rate.aftertouch", 56, ModSource.AFTERTOUCH, "after.lfo_rate", true, 0, 127),
        P("lfo1.wave.value", 19, null, "main.lfo_wave", true, 0, 127),
        P("lfo1.wave.lfo2", 57, ModSource.LFO2, "extra_lfo_2.lfo_1_wave", true, 0, 127),
        P("lfo1.wave.mod_wheel", 57, ModSource.WHEEL, "mod_w.lfo_wave", true, 0, 127),
        P("lfo1.wave.velocity", 57, ModSource.VELOCITY, "velo.lfo_wave", true, 0, 127),
        P("lfo1.wave.aftertouch", 57, ModSource.AFTERTOUCH, "after.lfo_wave", true, 0, 127),
        P("lfo1.delay.value", 20, null, "main.lfo_delay", true, 0, 127),
        P("lfo1.delay.lfo2", 58, ModSource.LFO2, "extra_lfo_2.lfo_1_delay", true, 0, 127),
        P("lfo1.delay.mod_wheel", 58, ModSource.WHEEL, "mod_w.lfo_delay", true, 0, 127),
        P("lfo1.delay.velocity", 58, ModSource.VELOCITY, "velo.lfo_delay", true, 0, 127),
        P("lfo1.delay.aftertouch", 58, ModSource.AFTERTOUCH, "after.lfo_delay", true, 0, 127),
        P("lfo1.fade.value", 21, null, "main.lfo_fade", true, 0, 127),
        P("lfo1.fade.lfo2", 59, ModSource.LFO2, "extra_lfo_2.lfo_1_fade", true, 0, 127),
        P("lfo1.fade.mod_wheel", 59, ModSource.WHEEL, "mod_w.lfo_fade", true, 0, 127),
        P("lfo1.fade.velocity", 59, ModSource.VELOCITY, "velo.lfo_fade", true, 0, 127),
        P("lfo1.fade.aftertouch", 59, ModSource.AFTERTOUCH, "after.lfo_fade", true, 0, 127),
        P("lfo1.type.value", 22, null, "lfo_settings.lfo_1_speed_mode", false, 0, 3),
        P("lfo1.key_sync.value", 23, null, "lfo_settings.lfo_1_sync_mode", false, 0, 1),
        P("lfo2.rate.value", 24, null, "lfo_2.lfo_rate", true, 0, 127),
        P("lfo2.rate.lfo2", 60, ModSource.LFO2, "extra_lfo_2.lfo_2_rate", true, 0, 127),
        P("lfo2.rate.mod_wheel", 60, ModSource.WHEEL, "extra_mod_w.lfo_2_rate", true, 0, 127),
        P("lfo2.rate.velocity", 60, ModSource.VELOCITY, "extra_velo.lfo_2_rate", true, 0, 127),
        P("lfo2.rate.aftertouch", 60, ModSource.AFTERTOUCH, "extra_after.lfo_2_rate", true, 0, 127),
        P("lfo2.wave.value", 25, null, "lfo_2.lfo_wave", true, 0, 127),
        P("lfo2.wave.lfo2", 61, ModSource.LFO2, "extra_lfo_2.lfo_2_wave", true, 0, 127),
        P("lfo2.wave.mod_wheel", 61, ModSource.WHEEL, "extra_mod_w.lfo_2_wave", true, 0, 127),
        P("lfo2.wave.velocity", 61, ModSource.VELOCITY, "extra_velo.lfo_2_wave", true, 0, 127),
        P("lfo2.wave.aftertouch", 61, ModSource.AFTERTOUCH, "extra_after.lfo_2_wave", true, 0, 127),
        P("lfo2.delay.value", 26, null, "lfo_2.lfo_delay", true, 0, 127),
        P("lfo2.delay.lfo2", 62, ModSource.LFO2, "extra_lfo_2.lfo_2_delay", true, 0, 127),
        P("lfo2.delay.mod_wheel", 62, ModSource.WHEEL, "extra_mod_w.lfo_2_delay", true, 0, 127),
        P("lfo2.delay.velocity", 62, ModSource.VELOCITY, "extra_velo.lfo_2_delay", true, 0, 127),
        P("lfo2.delay.aftertouch", 62, ModSource.AFTERTOUCH, "extra_after.lfo_2_delay", true, 0, 127),
        P("lfo2.fade.value", 27, null, "lfo_2.lfo_fade", true, 0, 127),
        P("lfo2.fade.lfo2", 63, ModSource.LFO2, "extra_lfo_2.lfo_2_fade", true, 0, 127),
        P("lfo2.fade.mod_wheel", 63, ModSource.WHEEL, "extra_mod_w.lfo_2_fade", true, 0, 127),
        P("lfo2.fade.velocity", 63, ModSource.VELOCITY, "extra_velo.lfo_2_fade", true, 0, 127),
        P("lfo2.fade.aftertouch", 63, ModSource.AFTERTOUCH, "extra_after.lfo_2_fade", true, 0, 127),
        P("lfo2.type.value", 28, null, "lfo_settings.lfo_2_speed_mode", false, 0, 3),
        P("lfo2.key_sync.value", 29, null, "lfo_settings.lfo_2_sync_mode", false, 0, 1),
        P("reverb.size.value", 75, null, "reverb.size", true, 0, 127),
        P("reverb.size.lfo2", 86, ModSource.LFO2, "extra_lfo_2.reverb_size", true, 0, 127),
        P("reverb.size.mod_wheel", 86, ModSource.WHEEL, "extra_mod_w.reverb_size", true, 0, 127),
        P("reverb.size.velocity", 86, ModSource.VELOCITY, "extra_velo.reverb_size", true, 0, 127),
        P("reverb.size.aftertouch", 86, ModSource.AFTERTOUCH, "extra_after.reverb_size", true, 0, 127),
        P("reverb.decay.value", 76, null, "reverb.decay", true, 0, 127),
        P("reverb.decay.lfo2", 87, ModSource.LFO2, "extra_lfo_2.reverb_decay", true, 0, 127),
        P("reverb.decay.mod_wheel", 87, ModSource.WHEEL, "extra_mod_w.reverb_decay", true, 0, 127),
        P("reverb.decay.velocity", 87, ModSource.VELOCITY, "extra_velo.reverb_decay", true, 0, 127),
        P("reverb.decay.aftertouch", 87, ModSource.AFTERTOUCH, "extra_after.reverb_decay", true, 0, 127),
        P("reverb.filter.value", 77, null, "reverb.filter", true, 0, 127),
        P("reverb.filter.lfo2", 88, ModSource.LFO2, "extra_lfo_2.reverb_filter", true, 0, 127),
        P("reverb.filter.mod_wheel", 88, ModSource.WHEEL, "extra_mod_w.reverb_filter", true, 0, 127),
        P("reverb.filter.velocity", 88, ModSource.VELOCITY, "extra_velo.reverb_filter", true, 0, 127),
        P("reverb.filter.aftertouch", 88, ModSource.AFTERTOUCH, "extra_after.reverb_filter", true, 0, 127),
        P("reverb.mix.value", 78, null, "reverb.mix", true, 0, 127),
        P("reverb.mix.lfo2", 89, ModSource.LFO2, "extra_lfo_2.reverb_mix", true, 0, 127),
        P("reverb.mix.mod_wheel", 89, ModSource.WHEEL, "extra_mod_w.reverb_mix", true, 0, 127),
        P("reverb.mix.velocity", 89, ModSource.VELOCITY, "extra_velo.reverb_mix", true, 0, 127),
        P("reverb.mix.aftertouch", 89, ModSource.AFTERTOUCH, "extra_after.reverb_mix", true, 0, 127),
        P("chord_0.root.value", null, null, "chord_1.root", false, -127, 127),
        P("chord_0.semi_1.value", null, null, "chord_1.semi_1", false, -127, 127),
        P("chord_0.semi_2.value", null, null, "chord_1.semi_2", false, -127, 127),
        P("chord_0.semi_3.value", null, null, "chord_1.semi_3", false, -127, 127),
        P("chord_0.semi_4.value", null, null, "chord_1.semi_4", false, -127, 127),
        P("chord_0.semi_5.value", null, null, "chord_1.semi_5", false, -127, 127),
        P("chord_1.root.value", null, null, "chord_2.root", false, 0, 127),
        P("chord_1.semi_1.value", null, null, "chord_2.semi_1", false, -127, 127),
        P("chord_1.semi_2.value", null, null, "chord_2.semi_2", false, -127, 127),
        P("chord_1.semi_3.value", null, null, "chord_2.semi_3", false, -127, 127),
        P("chord_1.semi_4.value", null, null, "chord_2.semi_4", false, -127, 127),
        P("chord_1.semi_5.value", null, null, "chord_2.semi_5", false, -127, 127),
        P("chord_2.root.value", null, null, "chord_3.root", false, 0, 127),
        P("chord_2.semi_1.value", null, null, "chord_3.semi_1", false, -127, 127),
        P("chord_2.semi_2.value", null, null, "chord_3.semi_2", false, -127, 127),
        P("chord_2.semi_3.value", null, null, "chord_3.semi_3", false, -127, 127),
        P("chord_2.semi_4.value", null, null, "chord_3.semi_4", false, -127, 127),
        P("chord_2.semi_5.value", null, null, "chord_3.semi_5", false, -127, 127),
        P("chord_3.root.value", null, null, "chord_4.root", false, 0, 127),
        P("chord_3.semi_1.value", null, null, "chord_4.semi_1", false, -127, 127),
        P("chord_3.semi_2.value", null, null, "chord_4.semi_2", false, -127, 127),
        P("chord_3.semi_3.value", null, null, "chord_4.semi_3", false, -127, 127),
        P("chord_3.semi_4.value", null, null, "chord_4.semi_4", false, -127, 127),
        P("chord_3.semi_5.value", null, null, "chord_4.semi_5", false, -127, 127),
        P("chord_4.root.value", null, null, "chord_5.root", false, 0, 127),
        P("chord_4.semi_1.value", null, null, "chord_5.semi_1", false, -127, 127),
        P("chord_4.semi_2.value", null, null, "chord_5.semi_2", false, -127, 127),
        P("chord_4.semi_3.value", null, null, "chord_5.semi_3", false, -127, 127),
        P("chord_4.semi_4.value", null, null, "chord_5.semi_4", false, -127, 127),
        P("chord_4.semi_5.value", null, null, "chord_5.semi_5", false, -127, 127),
        P("chord_5.root.value", null, null, "chord_6.root", false, 0, 127),
        P("chord_5.semi_1.value", null, null, "chord_6.semi_1", false, -127, 127),
        P("chord_5.semi_2.value", null, null, "chord_6.semi_2", false, -127, 127),
        P("chord_5.semi_3.value", null, null, "chord_6.semi_3", false, -127, 127),
        P("chord_5.semi_4.value", null, null, "chord_6.semi_4", false, -127, 127),
        P("chord_5.semi_5.value", null, null, "chord_6.semi_5", false, -127, 127),
        P("chord_6.root.value", null, null, "chord_7.root", false, 0, 127),
        P("chord_6.semi_1.value", null, null, "chord_7.semi_1", false, -127, 127),
        P("chord_6.semi_2.value", null, null, "chord_7.semi_2", false, -127, 127),
        P("chord_6.semi_3.value", null, null, "chord_7.semi_3", false, -127, 127),
        P("chord_6.semi_4.value", null, null, "chord_7.semi_4", false, -127, 127),
        P("chord_6.semi_5.value", null, null, "chord_7.semi_5", false, -127, 127),
        P("chord_7.root.value", null, null, "chord_8.root", false, 0, 127),
        P("chord_7.semi_1.value", null, null, "chord_8.semi_1", false, -127, 127),
        P("chord_7.semi_2.value", null, null, "chord_8.semi_2", false, -127, 127),
        P("chord_7.semi_3.value", null, null, "chord_8.semi_3", false, -127, 127),
        P("chord_7.semi_4.value", null, null, "chord_8.semi_4", false, -127, 127),
        P("chord_7.semi_5.value", null, null, "chord_8.semi_5", false, -127, 127),
    )

    val byName: Map<String, Param> = all.associateBy { it.name }

    /** Parameters for a MIDI CC: one for plain parameters, four (one per mod source) for mod matrix CCs. */
    val byCc: Map<Int, List<Param>> = all.filter { it.cc != null }.groupBy { it.cc!! }

    operator fun get(name: String): Param = byName.getValue(name)

    /** "osc.wave" + null → osc.wave.value; "osc.wave" + LFO2 → osc.wave.lfo2. Null if there is no such parameter. */
    fun of(base: String, mod: ModSource?): Param? = byName[base + "." + suffix(mod)]

    fun suffix(mod: ModSource?) = when (mod) {
        null -> "value"
        ModSource.LFO2 -> "lfo2"
        ModSource.WHEEL -> "mod_wheel"
        ModSource.VELOCITY -> "velocity"
        ModSource.AFTERTOUCH -> "aftertouch"
    }

    // Named parameters the UI uses directly
    const val VOICE_MODE = "osc.voice_mode.value"
    const val LEGATO = "osc.legato.value"
    const val CHORD = "pitch.chord.value"
    const val LFO1_TYPE = "lfo1.type.value"
    const val LFO1_SYNC = "lfo1.key_sync.value"
    const val LFO2_TYPE = "lfo2.type.value"
    const val LFO2_SYNC = "lfo2.key_sync.value"

    /** Voice modes, in the order of CC 17's values and the front panel. */
    val voiceModes = listOf("POLY", "UNI-A", "UNI-B", "TRI", "DUO", "MONO")
    val voiceModeHelp = listOf(
        "6 notes, 1 voice per note", "1 note, 6 voices per note", "1 note, 4 voices per note",
        "3 notes, 2 voices per note", "2 notes, 3 voices per note", "1 note, 1 voice per note",
    )
    /**
     * How many of a chord's 5 notes each voice mode plays: voices per note minus the played key itself (from the
     * Nymphes manual: UNI-A 6 voices per note, UNI-B 4, TRI 2, DUO 3). POLY and MONO play no chord notes.
     * The notes are taken in order, note 1 first.
     */
    val chordNotesPlayed = listOf(0, 5, 3, 1, 2, 0)

    val lfoTypes = listOf("BPM", "LOW", "HIGH", "TRACK")
    val lfoSync = listOf("FREE", "KEY")

    /** CC 16 value that selects chord n (0..7), and the CC range each chord covers. */
    val chordCcValue = listOf(0, 10, 28, 46, 64, 82, 100, 118)
    fun chordForCc(v: Int): Int = chordCcValue.indexOfLast { v >= it }.coerceAtLeast(0)
    fun chordRange(n: Int): String {
        val lo = chordCcValue[n]
        val hi = if (n == 7) 127 else chordCcValue[n + 1] - 1
        return "$lo-$hi"
    }
    val chordFields = listOf("root", "semi_1", "semi_2", "semi_3", "semi_4", "semi_5")
    val chordFieldLabels = listOf("ROOT", "SEMI 1", "SEMI 2", "SEMI 3", "SEMI 4", "SEMI 5")
}

/** A cell of the editor grid: a short title and the base name of its parameters. */
class Cell(val title: String, val base: String)

/** A panel of the editor: its cells, in rows. */
class Section(val title: String, val rows: List<List<Cell>>, val lfo: Int = 0)

object Layout {
    val oscillator = Section(
        "OSCILLATOR", listOf(
            listOf(Cell("PW", "osc.pulsewidth"), Cell("GLD", "pitch.glide"), Cell("DTN", "pitch.detune"),
                Cell("CHD", "pitch.chord"), Cell("EG", "pitch.eg")),
            listOf(Cell("WAVE", "osc.wave"), Cell("LVL", "mix.osc"), Cell("SUB", "mix.sub"),
                Cell("NOISE", "mix.noise"), Cell("LFO1", "pitch.lfo1")),
        )
    )
    val filter = Section(
        "FILTER", listOf(
            listOf(Cell("CUT", "lpf.cutoff"), Cell("RES", "lpf.resonance"), Cell("TRK", "lpf.tracking"),
                Cell("EG", "lpf.eg"), Cell("LFO1", "lpf.lfo1")),
            listOf(Cell("ATT", "filter_eg.attack"), Cell("DEC", "filter_eg.decay"), Cell("SUS", "filter_eg.sustain"),
                Cell("REL", "filter_eg.release"), Cell("HPF", "hpf.cutoff")),
        )
    )
    val amp = Section(
        "AMP", listOf(
            listOf(Cell("ATT", "amp_eg.attack"), Cell("DEC", "amp_eg.decay"), Cell("SUS", "amp_eg.sustain"),
                Cell("REL", "amp_eg.release"), Cell("LVL", "mix.level")),
        )
    )
    val lfo1 = Section(
        "LFO1", listOf(
            listOf(Cell("RATE", "lfo1.rate"), Cell("WAVE", "lfo1.wave"), Cell("DEL", "lfo1.delay"),
                Cell("FADE", "lfo1.fade")),
        ), lfo = 1
    )
    val reverb = Section(
        "REVERB", listOf(
            listOf(Cell("SIZE", "reverb.size"), Cell("DEC", "reverb.decay"), Cell("FILT", "reverb.filter"),
                Cell("MIX", "reverb.mix")),
        )
    )
    val lfo2 = Section(
        "LFO2", listOf(
            listOf(Cell("RATE", "lfo2.rate"), Cell("WAVE", "lfo2.wave"), Cell("DEL", "lfo2.delay"),
                Cell("FADE", "lfo2.fade")),
        ), lfo = 2
    )
}
