package com.qualcomm.robotcore.hardware;

/** A color sensor that also measures how far away the thing in front of it is. */
public interface ColorRangeSensor extends ColorSensor, NormalizedColorSensor, DistanceSensor, OpticalDistanceSensor, LightSensor {
}
