package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.Servo;

public class TurretControl {

    //Turret ratio is 2.75:1
    public void init(HardwareMap hwMap) {

        Servo servo = hwMap.get(CRServo.class, "turret");
        AnalogInput encoder = hwMap.get(AnalogInput.class, "analogInput0");

        double relativeAngle = 0;
    }

    private double shortestPath(double target, double current) {
        double diff = target - current;
        while (diff > 180) diff -= 2 * 180;
        while (diff < -180) diff += 2 * 180;
        return diff;
    }




}
