# libcoco.so -- XRoar (the Color Computer) and the desktop's session layer, staged
# into ../cpp-generated/coco by tools/core/stage-core.sh, plus the Android files
# here that stand in for the desktop's SDL audio device, SDL gamepads and
# debugger, and draw the picture.

cmake_minimum_required(VERSION 3.22.1)
project(coco C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# AGP's debug build is -O0 unless told otherwise, and an unoptimised core
# makes every timing measured on it worthless. Before any target.
add_compile_options($<IF:$<CONFIG:Debug>,-O2,-O3>)
add_link_options(-Wl,-z,max-page-size=16384 -Wl,--gc-sections)
add_compile_options(-ffunction-sections -fdata-sections -fvisibility=hidden)

set(GEN "${CMAKE_CURRENT_SOURCE_DIR}/../cpp-generated/coco")
set(CORE "${GEN}/core")
set(XR "${GEN}/xroar")
if(NOT EXISTS "${GEN}/.source-info")
  message(FATAL_ERROR "${GEN} is not staged: run tools/core/stage-core.sh")
endif()
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${GEN}/.source-info")

find_package(oboe REQUIRED CONFIG)
find_package(ZLIB REQUIRED)

# ---- XRoar: the desktop's lists (core/CMakeLists.txt) ----------------------------
set(XROAR_CORE_SOURCES
  src/ao.c
  src/auto_kbd.c
  src/ay891x.c
  src/becker.c
  src/blockdev.c
  src/breakpoint.c
  src/cart.c
  src/clock.c
  src/colourspace.c
  src/crc16.c
  src/crc32.c
  src/crclist.c
  src/dkbd.c
  src/events.c
  src/filter.c
  src/fs.c
  src/hexs19.c
  src/hkbd.c
  src/hkbd_joystick.c
  src/joystick.c
  src/keyboard.c
  src/logging.c
  src/machine.c
  src/mc10_cart.c
  src/messenger.c
  src/module.c
  src/mos6551.c
  src/ntsc.c
  src/null/ui_null.c
  src/null/ao_null.c
  src/part.c
  src/path.c
  src/printer.c
  src/ram.c
  src/rombank.c
  src/romlist.c
  src/screenshot.c
  src/serialise.c
  src/snapshot.c
  src/sndfile_compat.c
  src/sound.c
  src/tape.c
  src/tape_cas.c
  src/tape_sndfile.c
  src/ui.c
  src/vdg_pal.c
  src/vdg_palette.c
  src/vdisk.c
  src/vdrive.c
  src/vo.c
  src/vo_render.c
  src/xconfig.c
  src/xroar.c
  # MACHINE_ARCH_DRAGON
  src/dragon/coco.c
  src/dragon/immunity.c
  src/dragon/deluxecoco.c
  src/dragon/dragon.c
  src/dragon/dragon32.c
  src/dragon/dragon64.c
  src/dragon/dragonpro.c
  # MACHINE_ARCH_COCO3
  src/coco3.c
  # PART_MC6801 / PART_MC6809
  src/mc6801/mc6801.c
  src/mc6809/hd6309.c
  src/mc6809/mc6809.c
  # PART_MC6821
  src/mc6821.c
  # PART_MC6847
  src/mc6847/font-6847.c
  src/mc6847/font-6847t1.c
  src/mc6847/mc6847.c
  # PART_MC6883
  src/mc6883.c
  src/samx8.c
  # PART_TCC1014 (CoCo 3 GIME)
  src/tcc1014/font-gime.c
  src/tcc1014/tcc1014.c
  # CART_ARCH_DRAGON
  src/deltados.c
  src/dragondos.c
  src/gmc.c
  src/ide.c
  src/idecart.c
  src/ikon.c
  src/mooh.c
  src/mpi.c
  src/nx32.c
  src/orch90.c
  src/rsdos.c
  src/sn76489.c
  src/spi65.c
  src/spi_sdcard.c
  src/wd279x.c
)
list(TRANSFORM XROAR_CORE_SOURCES PREPEND "${XR}/")
set(XROAR_PORTALIB_SOURCES
  portalib/c-ctype.c
  portalib/c-strcasecmp.c
  portalib/c-strncasecmp.c
  portalib/delegate.c
  portalib/intfuncs.c
  portalib/pl-estrcpy.c
  portalib/sds.c
  portalib/sdsx.c
  portalib/slist.c
  portalib/strnlen.c
  portalib/strsep.c
  portalib/xmalloc.c
)
list(TRANSFORM XROAR_PORTALIB_SOURCES PREPEND "${XR}/")

add_library(xroar_core STATIC ${XROAR_CORE_SOURCES} ${XROAR_PORTALIB_SOURCES}
  "${CORE}/xroar/desktop/ui_desktop.c" "${CORE}/xroar/desktop/ao_desktop.c"
  "${CORE}/xroar/desktop/joystick_desktop.c")
target_compile_definitions(xroar_core PUBLIC HAVE_CONFIG_H=1 ROMPATH="." CONFPATH="."
  AUTOSAVE_PREFIX="." XROAR_DESKTOP_MODULES=1)
target_compile_options(xroar_core PRIVATE -w)
target_include_directories(xroar_core PUBLIC "${XR}" "${XR}/src" "${XR}/portalib" "${CORE}/xroar")

# ---- the session: the desktop's list less audio_sdl.c, the debugger and the Help.
# gamepad_sdl.c is compiled over compat/SDL3/. ---------------------------------------
set(SESSION "${CORE}/src")
add_library(coco SHARED
  "${CORE}/xroar/coco_host.c"
  "${SESSION}/session.c" "${SESSION}/settings.c" "${SESSION}/paths.c" "${SESSION}/roms.c"
  "${SESSION}/zipread.c" "${SESSION}/input_map.c" "${SESSION}/input.c" "${SESSION}/bindings.c"
  "${SESSION}/controls.c" "${SESSION}/keyboard.c" "${SESSION}/pad_assign.c"
  "${SESSION}/gamepad_sdl.c" "${SESSION}/fujinet_runtime.c"
  android_pads.cpp audio_android.cpp debug_none.c display.cpp jni_bridge.cpp)
target_compile_definitions(coco PRIVATE _GNU_SOURCE
  COCO_DEV_FUJINET_OUT="" COCO_INSTALL_DATADIR="" COCO_INSTALL_LIBDIR="")
target_include_directories(coco PRIVATE
  "${CMAKE_CURRENT_SOURCE_DIR}" "${CMAKE_CURRENT_SOURCE_DIR}/audio"
  "${CMAKE_CURRENT_SOURCE_DIR}/compat" "${CORE}/include" "${SESSION}" "${CORE}/debugger")
target_link_libraries(coco PRIVATE xroar_core ZLIB::ZLIB
  oboe::oboe android log EGL GLESv3 dl m)
