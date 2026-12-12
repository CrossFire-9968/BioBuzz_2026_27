package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;


public class Intake
{

    public DcMotor Intake;

    public CRServo IntakeServo1;
    public CRServo IntakeServo2;
    public CRServo TowerServo1;
    public CRServo TowerServo2;


    public void init(HardwareMap hwMap)
    {
        Intake = hwMap.get(DcMotor.class, "Intake");
        Intake.setDirection(DcMotorSimple.Direction.FORWARD);
        Intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        IntakeServo1 = hwMap.get(CRServo.class, "IntakeServo1");
        IntakeServo1.setDirection(CRServo.Direction.REVERSE);

        IntakeServo2 = hwMap.get(CRServo.class, "IntakeServo2");
        IntakeServo2.setDirection(CRServo.Direction.REVERSE);

        TowerServo1 = hwMap.get(CRServo.class, "TowerServo1");
        TowerServo1.setDirection(CRServo.Direction.FORWARD);

        TowerServo2 = hwMap.get(CRServo.class, "TowerServo2");
        TowerServo2.setDirection(CRServo.Direction.FORWARD);

        this.stop();
    }

    public void intakeSpeed(double power) {
        Intake.setPower(power);
    }
    public void intake() {
        Intake.setPower(-1);
        IntakeServo1.setPower(-1);
        IntakeServo2.setPower(0.5);
    }
    public void outake() {
        Intake.setPower(1);
        IntakeServo1.setPower(1);
        IntakeServo2.setPower(-1);
        TowerServo1.setPower(1);
        TowerServo2.setPower(-1);
    }
    public void launch () {
        Intake.setPower(-1);
        IntakeServo1.setPower(-1);
        IntakeServo2.setPower(1);
        TowerServo1.setPower(-1);
        TowerServo2.setPower(1);
    }

    public void stoptake() {
        
        Intake.setPower(0);
        IntakeServo1.setPower(0);
        IntakeServo2.setPower(0);
        TowerServo1.setPower(0);
        TowerServo2.setPower(0);
    }

    public void stop() {
        double stopPower = 0.0;
        Intake.setPower(stopPower);
    }
}
