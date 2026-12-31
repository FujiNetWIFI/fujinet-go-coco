/*
 * jni_bridge -- online.fujinet.go.coco.core.Native, over cocosession.h
 * and display.h. No behaviour lives here beyond marshalling and one lock.
 *
 * The lock: starting and stopping the machine takes it alone; a call that
 * needs the machine takes it shared and gives up when it cannot have it at
 * once, so the UI thread never waits for a start.
 *
 * Copyright (C) 2026 Thomas Cherryhomes
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
#include <android/native_window_jni.h>
#include <jni.h>

#include <cmath>
#include <mutex>
#include <shared_mutex>
#include <string>
#include <vector>

#include "cocosession.h"
#include "android_pads.h"
#include "audio_android.h"
#include "display.h"

#define FN(ret, name) \
  extern "C" JNIEXPORT ret JNICALL Java_online_fujinet_go_coco_core_Native_##name

namespace {

cocosession* g = nullptr;             // made once, never freed
std::shared_timed_mutex g_machine;

struct Machine {                       // the machine is there and stays there
  std::shared_lock<std::shared_timed_mutex> lock{g_machine, std::try_to_lock};
  explicit operator bool() const { return g && lock.owns_lock() && cocosession_is_running(g); }
};

std::string Str(JNIEnv* env, jstring s) {
  if (!s) return "";
  const char* c = env->GetStringUTFChars(s, nullptr);
  std::string r(c ? c : "");
  if (c) env->ReleaseStringUTFChars(s, c);
  return r;
}

// Not NewStringUTF: it aborts on bytes that are not UTF-8, and a log or a file
// name can hold any.
jstring JStr(JNIEnv* env, const std::string& s) {
  std::u16string out;
  out.reserve(s.size());
  for (size_t i = 0; i < s.size();) {
    const auto c = static_cast<unsigned char>(s[i]);
    const int n = c < 0x80 ? 1 : (c >> 5) == 6 ? 2 : (c >> 4) == 14 ? 3 : (c >> 3) == 30 ? 4 : 0;
    uint32_t cp = n == 1 ? c : n ? c & (0x7F >> n) : 0;
    bool ok = n && i + n <= s.size();
    for (int k = 1; ok && k < n; ++k) {
      const auto d = static_cast<unsigned char>(s[i + k]);
      ok = (d & 0xC0) == 0x80;
      cp = cp << 6 | (d & 0x3F);
    }
    if (!ok || cp > 0x10FFFF) { out.push_back(0xFFFD); ++i; continue; }
    if (cp >= 0x10000) {
      out.push_back(static_cast<char16_t>(0xD800 + ((cp - 0x10000) >> 10)));
      out.push_back(static_cast<char16_t>(0xDC00 + ((cp - 0x10000) & 0x3FF)));
    } else out.push_back(static_cast<char16_t>(cp));
    i += n;
  }
  return env->NewString(reinterpret_cast<const jchar*>(out.data()), static_cast<jsize>(out.size()));
}
jstring JStr(JNIEnv* env, const char* s) { return s ? JStr(env, std::string(s)) : nullptr; }

jboolean B(bool v) { return v ? JNI_TRUE : JNI_FALSE; }

}  // namespace

/* ---- lifecycle (on the session's worker thread) ----------------------------- */

FN(jboolean, create)(JNIEnv* env, jobject, jstring config_dir, jstring data_dir) {
  if (g) return JNI_TRUE;
  const std::string config = Str(env, config_dir), data = Str(env, data_dir);
  setenv("HOME", data.c_str(), 1);
  cocosession_paths paths{};
  paths.config_dir = config.c_str();
  paths.data_dir = data.c_str();
  paths.fujinet_lib = "libfujinet.so";            // the app's own, by the linker's search
  g = cocosession_new(&paths);
  if (g) {
    display::SetOptions(cocosession_get_int(g, "smooth", 0));
    AudioSetVolume(cocosession_get_int(g, "volume", 100));
    display::Start(g);
  }
  return B(g);
}

namespace {
bool Start() {
  cocosession_start_opts opts;
  cocosession_default_opts(g, &opts);
  display::MachineStarting();
  if (cocosession_start(g, &opts) == 0) return true;
  display::MachineStopped();
  return false;
}
void Stop() {
  cocosession_stop(g);
  display::MachineStopped();
}
}  // namespace

FN(jboolean, start)(JNIEnv*, jobject) {
  const std::unique_lock lock(g_machine);
  return B(g && (cocosession_is_running(g) || Start()));
}
/* What the settings say now: new ROMs, another FujiNet. */
FN(jboolean, restart)(JNIEnv*, jobject) {
  const std::unique_lock lock(g_machine);
  if (!g) return JNI_FALSE;
  if (cocosession_is_running(g)) Stop();
  return B(Start());
}
/* The power switch: memory is lost, and FujiNet starts again too. */
FN(void, powerCycle)(JNIEnv*, jobject) {
  const std::unique_lock lock(g_machine);
  if (!g || !cocosession_is_running(g)) return;
  if (cocosession_fujinet_restart(g) != 0) cocosession_reset(g);        // another device's FujiNet
}
FN(void, stop)(JNIEnv*, jobject) {
  const std::unique_lock lock(g_machine);
  if (!g) return;
  Stop();
  cocosession_settings_flush(g);
}

FN(jboolean, isRunning)(JNIEnv*, jobject) { return B(g && cocosession_is_running(g)); }
FN(jstring, lastError)(JNIEnv* env, jobject) { return JStr(env, g ? cocosession_last_error(g) : "no session"); }

/* The machine starts as from power-on; FujiNet carries on. */
FN(void, reset)(JNIEnv*, jobject) { if (const Machine m; m) cocosession_reset(g); }

/* ---- the machine ---------------------------------------------------------------- */

/* Which: 0 machines, 1 TV inputs, 2 artifact colors, 3 processors. Null past the end. */
FN(jstring, optionName)(JNIEnv* env, jobject, jint which, jint i) {
  switch (which) {
    case 0: return JStr(env, cocosession_machine_name(i));
    case 1: return JStr(env, cocosession_tv_input_name(i));
    case 2: return JStr(env, cocosession_ccr_name(i));
    case 3: return JStr(env, cocosession_cpu_name(i));
    default: return nullptr;
  }
}
FN(jint, option)(JNIEnv*, jobject, jint which) {
  if (!g) return 0;
  switch (which) {
    case 0: return cocosession_machine(g);
    case 1: return cocosession_tv_input(g);
    case 2: return cocosession_ccr(g);
    default: return cocosession_cpu(g);
  }
}
/* Applied to the running machine, and saved. */
FN(void, setOption)(JNIEnv*, jobject, jint which, jint i) {
  const std::shared_lock lock(g_machine);
  if (!g) return;
  switch (which) {
    case 0: cocosession_set_machine(g, i); break;
    case 1: cocosession_set_tv_input(g, i); break;
    case 2: cocosession_set_ccr(g, i); break;
    default: cocosession_set_cpu(g, i); break;
  }
}
FN(jboolean, tvInputSupported)(JNIEnv*, jobject, jint machine, jint input) {
  return B(cocosession_tv_input_supported(machine, input));
}
FN(jstring, romsPath)(JNIEnv* env, jobject) { return JStr(env, g ? cocosession_roms_path(g) : ""); }
FN(jstring, sdPath)(JNIEnv* env, jobject) { return JStr(env, g ? cocosession_sd_path(g) : ""); }

/* ---- picture and sound ------------------------------------------------------- */

FN(void, setSurface)(JNIEnv* env, jobject, jobject surface) {
  display::SetWindow(surface ? ANativeWindow_fromSurface(env, surface) : nullptr);
}
FN(void, setSurfaceSize)(JNIEnv*, jobject, jint w, jint h) { display::SetSize(w, h); }
FN(void, setDisplayOptions)(JNIEnv*, jobject, jboolean smooth) {
  if (g) cocosession_set_int(g, "smooth", smooth ? 1 : 0);
  display::SetOptions(smooth);
}
FN(void, setVisible)(JNIEnv*, jobject, jboolean on) { display::SetVisible(on); }
FN(jstring, report)(JNIEnv* env, jobject) { return JStr(env, g ? display::Report() : ""); }
FN(jlong, frameCount)(JNIEnv*, jobject) { return g ? static_cast<jlong>(cocosession_frame_count(g)) : 0; }
/* Width, height, then the pixels. */
FN(jintArray, screenshot)(JNIEnv* env, jobject) {
  if (!g) return nullptr;
  std::vector<uint32_t> px(2 + COCOSESSION_FB_MAX_WIDTH * COCOSESSION_FB_MAX_HEIGHT);
  uint64_t serial = 0;
  int w = 0, h = 0;
  if (!cocosession_copy_frame(g, px.data() + 2, &serial, &w, &h)) return nullptr;
  const jsize n = 2 + w * h;
  for (jsize i = 2; i < n; ++i) px[i] |= 0xFF000000u;
  px[0] = static_cast<uint32_t>(w);
  px[1] = static_cast<uint32_t>(h);
  jintArray out = env->NewIntArray(n);
  if (out) env->SetIntArrayRegion(out, 0, n, reinterpret_cast<const jint*>(px.data()));
  return out;
}
FN(void, setVolume)(JNIEnv*, jobject, jint percent) {
  if (g) cocosession_set_int(g, "volume", percent);
  AudioSetVolume(percent);
}
FN(void, setGain)(JNIEnv*, jobject, jfloat gain) { AudioSetGain(gain); }

/* ---- settings ------------------------------------------------------------------ */

FN(jint, getInt)(JNIEnv* env, jobject, jstring key, jint def) {
  return g ? cocosession_get_int(g, Str(env, key).c_str(), def) : def;
}
FN(void, setInt)(JNIEnv* env, jobject, jstring key, jint value) {
  if (g) cocosession_set_int(g, Str(env, key).c_str(), value);
}
FN(jstring, getStr)(JNIEnv* env, jobject, jstring key, jstring def) {
  const std::string d = Str(env, def);
  return JStr(env, g ? cocosession_get_str(g, Str(env, key).c_str(), d.c_str()) : d.c_str());
}
FN(void, setStr)(JNIEnv* env, jobject, jstring key, jstring value) {
  if (g) cocosession_set_str(g, Str(env, key).c_str(), Str(env, value).c_str());
}
FN(void, flush)(JNIEnv*, jobject) { if (g) cocosession_settings_flush(g); }

/* ---- the joysticks ------------------------------------------------------------------ */

FN(void, press)(JNIEnv*, jobject, jint target, jboolean down) { if (g) cocosession_press(g, target, down); }
/* The touch stick on a port: -1 to 1 each way, down and right positive, and the
 * buttons as bits. */
FN(void, stick)(JNIEnv*, jobject, jint port, jfloat x, jfloat y, jint buttons) {
  if (g) cocosession_pointer_set(g, port, static_cast<int>(lroundf(x * 1000)), static_cast<int>(lroundf(y * 1000)),
                                 static_cast<unsigned>(buttons));
}
FN(void, setAnalog)(JNIEnv*, jobject, jboolean on) { if (g) cocosession_set_analog(g, on); }
FN(void, releaseAll)(JNIEnv*, jobject) {
  if (!g) return;
  cocosession_release_all(g);
  for (int port = 0; port < COCOSESSION_JOYSTICK_PORTS; ++port) cocosession_pointer_set(g, port, 0, 0, 0);
  cocosession_keyboard_release(g);
}

/* What the controls' art follows, in one call: each port's buttons, the pad
 * generation, running, the machine, the FujiNet link; and each port's stick. */
FN(void, controls)(JNIEnv* env, jobject, jintArray out, jfloatArray axes) {
  jint v[6] = {};
  jfloat a[4] = {};
  if (g) {
    for (int port = 0; port < COCOSESSION_JOYSTICK_PORTS; ++port) {
      int x = 0, y = 0;
      cocosession_joystick_held(g, port, &x, &y);
      a[port * 2] = x / 1000.f;
      a[port * 2 + 1] = y / 1000.f;
      v[port] = static_cast<jint>(cocosession_buttons_held(g, port));
    }
    v[2] = static_cast<jint>(cocosession_gamepad_generation(g));
    v[4] = cocosession_machine(g);
    if (const Machine m; m) {
      v[3] = 1;
      v[5] = cocosession_fujinet_link(g);
    }
  }
  env->SetIntArrayRegion(out, 0, 6, v);
  env->SetFloatArrayRegion(axes, 0, 4, a);
}

/* ---- keyboards ---------------------------------------------------------------------- */

/* A hardware key: the bindings have the first look. */
FN(void, key)(JNIEnv*, jobject, jint keysym, jint unicode, jboolean down, jboolean ctrl, jboolean shift) {
  if (!g) return;
  if (const Machine m; m)
    cocosession_key(g, down, static_cast<uint32_t>(keysym), static_cast<uint32_t>(unicode), ctrl, shift);
}
FN(jstring, keysymName)(JNIEnv* env, jobject, jint keysym) {
  char name[64] = "";
  cocosession_keysym_name(static_cast<uint32_t>(keysym), name, sizeof name);
  return JStr(env, name);
}
/* The on-screen keyboard: a cap a line, "label\tshifted\tx\ty\tw\th\tkind",
 * after a line with the whole width and height. */
FN(jstring, keyboard)(JNIEnv* env, jobject, jint machine) {
  int n = 0;
  float w = 0, h = 0;
  const coco_keycap* caps = cocosession_keyboard_layout(machine, &n, &w, &h);
  std::string s = std::to_string(w) + "\t" + std::to_string(h);
  for (int i = 0; i < n; ++i) {
    const coco_keycap& c = caps[i];
    s += "\n";
    s += c.label ? c.label : "";
    s += "\t";
    s += c.shifted ? c.shifted : "";
    for (const float v : {c.left, c.top, c.wide, c.high}) s += "\t" + std::to_string(v);
    s += "\t" + std::to_string(c.kind);
  }
  return JStr(env, s);
}
FN(void, keyboardPress)(JNIEnv*, jobject, jint cap, jboolean down) {
  if (const Machine m; m) cocosession_keyboard_press(g, cap, down);
}
FN(void, keyboardRepeat)(JNIEnv*, jobject, jint cap) {
  if (const Machine m; m) cocosession_keyboard_repeat(g, cap);
}
FN(void, keyboardRelease)(JNIEnv*, jobject) { if (g) cocosession_keyboard_release(g); }
/* A cap each: bit 0 down, bit 1 latched. */
FN(void, keyboardHeld)(JNIEnv* env, jobject, jintArray out) {
  const jsize n = env->GetArrayLength(out);
  std::vector<jint> v(static_cast<size_t>(n));
  if (g) for (jsize i = 0; i < n; ++i) v[i] = cocosession_keyboard_held(g, i);
  env->SetIntArrayRegion(out, 0, n, v.data());
}

/* ---- bindings --------------------------------------------------------------------- */

FN(jstring, targetName)(JNIEnv* env, jobject, jint target) { return JStr(env, coco_target_name(target)); }
FN(jint, bindingKey)(JNIEnv*, jobject, jint target) { return g ? static_cast<jint>(cocosession_binding_get(g, target).keysym) : 0; }
FN(jint, bindingButton)(JNIEnv*, jobject, jint target) { return g ? cocosession_binding_get(g, target).button : -1; }
/* The key as the bindings know it, or 0 for one that cannot be bound. */
FN(jint, bindableKey)(JNIEnv*, jobject, jint keysym, jint unicode) {
  return static_cast<jint>(cocosession_bindable_key(static_cast<uint32_t>(keysym), static_cast<uint32_t>(unicode)));
}
/* Both answer with the control it was taken from, or "". */
FN(jstring, bindKey)(JNIEnv* env, jobject, jint target, jint keysym) {
  char stolen[256] = "";
  if (g) cocosession_binding_set_key(g, target, static_cast<uint32_t>(keysym), stolen, sizeof stolen);
  return JStr(env, stolen);
}
FN(jstring, bindButton)(JNIEnv* env, jobject, jint target, jint button) {
  char stolen[256] = "";
  if (g) cocosession_binding_set_button(g, target, button, stolen, sizeof stolen);
  return JStr(env, stolen);
}
FN(void, bindingClear)(JNIEnv*, jobject, jint target) {
  if (!g) return;
  cocosession_binding_set_key(g, target, 0, nullptr, 0);
  cocosession_binding_set_button(g, target, COCO_PAD_BTN_NONE, nullptr, 0);
}
FN(void, bindingsReset)(JNIEnv*, jobject) { if (g) cocosession_bindings_reset(g); }
FN(jstring, padInputName)(JNIEnv* env, jobject, jint id) { return JStr(env, coco_pad_button_name(id)); }

/* ---- gamepads ---------------------------------------------------------------------- */

FN(void, padAdded)(JNIEnv* env, jobject, jint device, jstring name, jstring descriptor, jboolean mapped) {
  android_pads::Added(device, Str(env, name), Str(env, descriptor), mapped);
}
FN(void, padRemoved)(JNIEnv*, jobject, jint device) { android_pads::Removed(device); }
FN(void, padButton)(JNIEnv*, jobject, jint device, jint button, jboolean down) {
  android_pads::Button(device, button, down);
}
FN(void, padAxes)(JNIEnv* env, jobject, jint device, jfloatArray axes) {
  float v[8] = {};
  env->GetFloatArrayRegion(axes, 0, 8, v);
  android_pads::Axes(device, v);
}
FN(void, padsRelease)(JNIEnv*, jobject) { android_pads::ReleaseAll(); }

FN(jint, padCount)(JNIEnv*, jobject) { const Machine m; return m ? cocosession_gamepad_count(g) : 0; }
FN(jstring, padName)(JNIEnv* env, jobject, jint i) {
  char name[128] = "";
  if (const Machine m; m) cocosession_gamepad_name(g, i, name, sizeof name);
  return JStr(env, name);
}
FN(void, padAssign)(JNIEnv*, jobject, jint i, jint port) { if (const Machine m; m) cocosession_gamepad_assign(g, i, port); }
FN(jint, padAssignment)(JNIEnv*, jobject, jint i) { const Machine m; return m ? cocosession_gamepad_assignment(g, i) : -1; }
FN(jint, padPort)(JNIEnv*, jobject, jint i) { const Machine m; return m ? cocosession_gamepad_effective_port(g, i) : -1; }
FN(jstring, padEvent)(JNIEnv* env, jobject) {
  char text[160] = "";
  if (g) cocosession_gamepad_last_event(g, text, sizeof text);
  return JStr(env, text);
}
FN(void, captureBegin)(JNIEnv*, jobject) { if (const Machine m; m) cocosession_gamepad_capture_begin(g); }
FN(void, captureCancel)(JNIEnv*, jobject) { if (const Machine m; m) cocosession_gamepad_capture_cancel(g); }
/* The captured button, or -2 while there is none. */
FN(jint, capturePoll)(JNIEnv*, jobject) {
  int id = -2;
  if (const Machine m; m && !cocosession_gamepad_capture_poll(g, &id)) id = -2;
  return id;
}
/* ---- FujiNet -------------------------------------------------------------------------- */

FN(jboolean, fujinetRunning)(JNIEnv*, jobject) { return B(g && cocosession_fujinet_running(g)); }
FN(jboolean, fujinetExternal)(JNIEnv*, jobject) { return B(g && cocosession_fujinet_external(g)); }
FN(jstring, fujinetEndpoint)(JNIEnv* env, jobject) { return JStr(env, g ? cocosession_becker_endpoint(g) : ""); }
FN(jstring, webUiUrl)(JNIEnv* env, jobject) { return JStr(env, g ? cocosession_fujinet_webui_url(g) : ""); }
FN(jstring, fujinetLog)(JNIEnv* env, jobject) {
  std::vector<char> text(256 * 1024);
  if (g) cocosession_fujinet_copy_log(g, text.data(), static_cast<int>(text.size()));
  return JStr(env, text.data());
}
FN(jboolean, fujinetRestart)(JNIEnv*, jobject) {
  const std::shared_lock lock(g_machine);
  return B(g && cocosession_fujinet_restart(g) == 0);
}
/* FujiNet's own web page restarts it by ending it. */
FN(jboolean, fujinetEnded)(JNIEnv*, jobject) { const Machine m; return B(m && cocosession_fujinet_ended(g)); }
FN(jboolean, validHostPort)(JNIEnv* env, jobject, jstring text) {
  char host[80];
  int port;
  return B(cocosession_parse_hostport(Str(env, text).c_str(), host, sizeof host, &port) == 0);
}
