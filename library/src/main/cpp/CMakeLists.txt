cmake_minimum_required(VERSION 3.22.1)
project("jnicallback")

add_library(${CMAKE_PROJECT_NAME} SHARED jnicallback.cpp)
target_link_libraries(${CMAKE_PROJECT_NAME} PRIVATE android log)