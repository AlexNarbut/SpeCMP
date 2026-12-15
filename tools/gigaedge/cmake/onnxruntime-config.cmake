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
        IMPORTED_LOCATION "${voice_prefix}/lib/libonnxruntime.1.23.2.dylib")
endif()
set_target_properties(onnxruntime::onnxruntime PROPERTIES
    INTERFACE_INCLUDE_DIRECTORIES "${voice_prefix}/include")
