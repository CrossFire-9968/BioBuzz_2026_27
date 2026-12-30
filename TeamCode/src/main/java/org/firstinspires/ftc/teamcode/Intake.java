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
    private Servo ServoArm1;
    //        left side ^
    private Servo ServoArm2;
    //        right side ^

    boolean FlowerMechState;

    public void init(HardwareMap hwMap)
    {
        Intake = hwMap.get(DcMotor.class, "Intake");
        Intake.setDirection(DcMotorSimple.Direction.FORWARD);
        Intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        IntakeServo1 = hwMap.get(CRServo.class, "IntakeServo1");
        IntakeServo1.setDirection(CRServo.Direction.FORWARD);

        IntakeServo2 = hwMap.get(CRServo.class, "IntakeServo2");
        IntakeServo2.setDirection(CRServo.Direction.FORWARD);

        TowerServo1 = hwMap.get(CRServo.class, "TowerServo1");
        TowerServo1.setDirection(CRServo.Direction.FORWARD);

        TowerServo2 = hwMap.get(CRServo.class, "TowerServo2");
        TowerServo2.setDirection(CRServo.Direction.FORWARD);

        ServoArm1 = hwMap.get(Servo.class, "ServoArm1");
        ServoArm2 = hwMap.get(Servo.class, "ServoArm2");
        ServoArm2.setDirection(Servo.Direction.FORWARD);




        this.stop();
    }

//    public void intakeSpeed(double power) {
//        Intake.setPower(power);
//    }
    public void intake() {
        Intake.setPower(-1);
        IntakeServo1.setPower(1);
        IntakeServo2.setPower(-1);
    }
    public void outake() {
        Intake.setPower(1);
        IntakeServo1.setPower(-1);
        IntakeServo2.setPower(1);
    }
    public void launch() {
        Intake.setPower(-1);
        IntakeServo1.setPower(1);
        IntakeServo2.setPower(-1);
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
    public void PositionHome()
    {
        double homePosition1 = 0.87;
        double homePosition2 = 0.13;

        ServoArm1.setPosition(homePosition1);
        ServoArm2.setPosition(homePosition2);
    }
    public void PositionPastHome() {

        double PastHome1 = .93;
        double PastHome2 = .07;

        ServoArm1.setPosition(PastHome1);
        ServoArm2.setPosition(PastHome2);
    }
    public void PositionDeployed()
    {
        double DeployedPosition1 = 0.47;

        double DeployedPosition2 = 0.51;
        ServoArm1.setPosition(DeployedPosition1);
        ServoArm2.setPosition(DeployedPosition2);
    }
    public void EmptyFlower() {
        if(FlowerMechState == false) {
            FlowerMechState = true;
            PositionDeployed();
            intake();
        }
        else if (FlowerMechState == true) {
            FlowerMechState = false;
            PositionHome();
            stoptake();
        }
    }
    public void stop() {
        double stopPower = 0.0;
        Intake.setPower(stopPower);
    }
}