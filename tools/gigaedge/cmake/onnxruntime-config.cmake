list(GET CMAKE_PREFIX_PATH 0 voice_prefix)
if(IOS)
    add_library(onnxruntime::onnxruntime STATIC IMPORTED)
    set_target_properties(onnxruntime::onnxruntime PROPERTIES
        IMPORTED_LOCATION "${voice_prefix}/lib/libonnxruntime.a")
elseif(WIN32)
    add_library(onnxruntime::onnxruntime SHARED IMPORTED)
    set_target_properties(onnxruntime::onnxruntime PROPERTIES
        IMPORTED_IMPLIB "${voice_prefix}/lib/onnxruntime.lib"
        IMPORTED_LOCATION "${voice_prefix}/lib/onnxruntime.dll")
elseif(NOT APPLE)
    add_library(onnxruntime::onnxruntime SHARED IMPORTED)
    set_target_properties(onnxruntime::onnxruntime PROPERTIES
        IMPORTED_LOCATION "${voice_prefix}/lib/libonnxruntime.so")
else()
    add_library(onnxruntime::onnxruntime SHARED IMPORTED)
    set_target_properties(onnxruntime::onnxruntime PROPERTIES
        IMPORTED_LOCATION "${voice_prefix}/lib/libonnxruntime.dylib")
endif()
# Changes of the pin must invalidate objects even when the archive preserves old header timestamps.
set(voice_version_file "${CMAKE_CURRENT_LIST_DIR}/../ort.version")
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${voice_version_file}")
file(STRINGS "${voice_version_file}" voice_ort_version LIMIT_COUNT 1)
set_target_properties(onnxruntime::onnxruntime PROPERTIES
    INTERFACE_COMPILE_DEFINITIONS "SPECMP_ORT_VERSION=\"${voice_ort_version}\""
    INTERFACE_INCLUDE_DIRECTORIES "${voice_prefix}/include")
