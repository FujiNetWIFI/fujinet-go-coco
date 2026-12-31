/*
 * debug_none -- the debugger's side of the session, in an app without one, and
 * the ROMs compiled into the desktop: here FujiDOS is an asset.
 *
 * Copyright (C) 2026 Thomas Cherryhomes
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
#include <stddef.h>

#include "session_internal.h"
#include "cocodebug.h"
#include "cocovidcap.h"
#include "cocovidtab.h"
#include "roms_embedded.h"

cocodebug *cocodebug_create(cocosession *s) { (void)s; return NULL; }
void cocodebug_destroy(cocodebug *d) { (void)d; }
int  cocodebug_session_frame(cocosession *s) { (void)s; return 0; }
void cocodebug_resume_for_stop(cocodebug *d) { (void)d; }
void cocodebug_trace_install(cocodebug *d) { (void)d; }
void cocodebug_set_engaged(cocodebug *d, int engaged) { (void)d; (void)engaged; }
void cocodebug_pause(cocodebug *d) { (void)d; }
void cocodebug_set_video_text(int (*fn)(cocodebug *, const char *, char *, int)) { (void)fn; }

int  cocovid_console_text(cocodebug *d, const char *section, char *dst, int dstsz)
{ (void)d; (void)section; (void)dst; (void)dstsz; return 0; }
void cocovid_host_frame(const uint32_t *px, int w, int h) { (void)px; (void)w; (void)h; }

const coco_embedded_rom coco_embedded_roms[] = { { NULL, NULL, 0, 0 } };
const int coco_embedded_rom_count = 0;
const int coco_embedded_system_roms = 0;
