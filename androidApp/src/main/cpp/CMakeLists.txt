# Optional Discord Social SDK 1.10.19337 bridge. The licensed prefab/AAR owns transport.
cmake_minimum_required(VERSION 3.22.1)
project(natune_discord_social LANGUAGES CXX)

if(NOT NATUNE_DISCORD_SOCIAL_SDK)
    message(FATAL_ERROR "NATUNE_DISCORD_SOCIAL_SDK must be enabled for this build")
endif()

find_package(discord_partner_sdk REQUIRED CONFIG)

add_library(natune_discord_social SHARED jni/discord_social_jni.cpp)
target_compile_features(natune_discord_social PRIVATE cxx_std_17)
target_link_libraries(natune_discord_social PRIVATE discord_partner_sdk::discord_partner_sdk)
target_compile_options(natune_discord_social PRIVATE -fexceptions -fvisibility=hidden)
target_link_options(natune_discord_social PRIVATE "-Wl,-z,max-page-size=16384")
