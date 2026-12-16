
package org.firstinspires.ftc.teamcode;

import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.sequential;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

public class BrannonQuickLauncher {

    public DcMotorEx Launcher1;

    public double kp = 55;
    public double ki = 0.4;
    public double kd = 0.5;
    public double f = 0.95;

    //FireSpeed is in Degrees per second
    public double FireSpeed = 30;
    //155 is a good FireSpeed for swapped robot/forward spin.

    public void init(HardwareMap hwMap) {

        Launcher1 = hwMap.get(DcMotorEx.class, "Launcher1");
        Launcher1.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
        Launcher1.setDirection(DcMotorEx.Direction.FORWARD);

        //setPID();
    }

    public void setPID() {
        PIDFCoefficients pidfNew = new PIDFCoefficients(kp, ki, kd, f);
        Launcher1.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);
    }

    public void simpleLaunch(){
            Launcher1.setVelocity(FireSpeed, AngleUnit.DEGREES);
        }

    public void simpleLaunchOff(){
        Launcher1.setVelocity(0);
    }

//    public void stop() {
//        LaunchOff();
//    }
}
