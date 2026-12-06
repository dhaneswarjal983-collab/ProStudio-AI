cmake_minimum_required(VERSION 3.22.1)
project(prostudiodecoder LANGUAGES C CXX)

add_library(prostudiodecoder SHARED native_dng_decoder.cpp)

find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)
find_library(log-lib log)
find_library(dl-lib dl)

target_link_libraries(prostudiodecoder
    ${android-lib}
    ${jnigraphics-lib}
    ${log-lib}
    ${dl-lib}
)
