# Lab 6 – Reading Android Device Sensors

**Course:** COMP3074 – Mobile App Development I
**Student:** Martins Madubuchi
**Tech:** Kotlin + Jetpack Compose

## Overview
An Android app that reads the ambient temperature sensor and the gyroscope
and displays live readings in a Jetpack Compose UI. Listeners are registered
in `onResume()` and unregistered in `onPause()`. Missing sensors are handled
without crashing.

## Independent Practice (Part 18)
Added a third sensor: **Ambient Light** (`Sensor.TYPE_LIGHT`), displayed in lux.

## Test Device & Sensor Availability
- **Device:** Android Emulator – Pixel 6 (API 37.1)
- **Ambient temperature:** Available (virtual sensor). Set to 23 °C via
  Extended Controls → Virtual sensors → Additional sensors.
- **Gyroscope:** Available (virtual sensor). Values ≈ 0.000 rad/s when still.
- **Light (extension):** Available (virtual sensor). Set to 500 lx.

## Screenshot
![Sensor Monitor running](screenshots/sensor-monitor.png)

## Reflection Questions

**1. Why must getDefaultSensor() be treated as potentially returning null?**
Android devices are not required to have every sensor. If the sensor is not
present, getDefaultSensor() returns null. Using it without checking would
crash the app, so it is stored as `Sensor?` and only registered with `?.let`.

**2. Why should sensor listeners be unregistered when the activity is paused?**
When paused, the user is not viewing the data. Continuing to listen wastes
battery and CPU. Unregistering in onPause() and re-registering in onResume()
means the app only listens while the data is needed.

**3. What is the difference between gyroscope angular velocity and device orientation?**
The gyroscope measures how fast the device is rotating around each axis.
Orientation is which way the device is facing. Gyroscope values return to
about zero when the device stops moving, even if it is tilted.

**4. What units are used for the gyroscope values in this lab?**
Radians per second (rad/s) for the X, Y and Z axes.

**5. Why is battery temperature not a valid replacement for TYPE_AMBIENT_TEMPERATURE?**
Battery temperature measures the battery itself, which heats up from
charging, processor use and the user's hand. It does not reflect the
temperature of the surrounding air.

**6. How does mutableStateOf allow a SensorEvent callback to update the Compose UI?**
The readings are stored in mutableStateOf variables, which Compose observes.
When onSensorChanged() assigns a new value, Compose detects the change and
recomposes the composables that read it, so the screen updates automatically.