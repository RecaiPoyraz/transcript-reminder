cmake_minimum_required(VERSION 3.15)
project(TranscriptReminderBrowserHost LANGUAGES C)
add_executable(TranscriptReminderBrowserHost host.c)
set_property(TARGET TranscriptReminderBrowserHost PROPERTY C_STANDARD 11)
if(MSVC)
    target_compile_definitions(TranscriptReminderBrowserHost PRIVATE _CRT_SECURE_NO_WARNINGS)
    # Keep the host independent of a separately installed Visual C++ runtime.
    set_property(TARGET TranscriptReminderBrowserHost PROPERTY MSVC_RUNTIME_LIBRARY MultiThreaded)
endif()
