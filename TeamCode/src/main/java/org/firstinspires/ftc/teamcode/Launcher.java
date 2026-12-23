
package org.firstinspires.ftc.teamcode;

import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.sequential;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

public class Launcher {

    public DcMotorEx Launcher1;
//    public DcMotor Launcher2;

//    public Intake intake = new Intake();


    public double kp = 80;
    public double ki = 0.4;
    public double kd = 0.5;
    public double f = 0.95;
    public double autoWaitTime = 0;

    //FireSpeed is in Degrees per second
    public double FireSpeed = 150;
    //155 is a good FireSpeed for swapped robot/forward spin.

//    private final double CarouselPos1 = 0;
//    private final double CarouselPos2 = 0.8;

    public enum State {
        ServoWheels,
        FlipUp,
        FlipDown
    }


    public void init(HardwareMap hwMap) {
//        intake.init(hwMap);

        Launcher1 = hwMap.get(DcMotorEx.class, "Launcher1");
        Launcher1.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
        Launcher1.setDirection(DcMotorEx.Direction.FORWARD);

        setPID();

    }

    public void setPID() {
        PIDFCoefficients pidfNew = new PIDFCoefficients(kp, ki, kd, f);
        Launcher1.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);
    }

    public void SpoolUpAndLaunch(double Distance) {
        FireSpeed = 147 + -0.244*Distance + 0.00836*Distance*Distance;
        Launcher1.setVelocity(FireSpeed, AngleUnit.DEGREES);
    }
    public void LaunchStop() {
        Launcher1.setVelocity(0);
    }
}