package org.firstinspires.ftc.teamcode;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.Servo;

public class TurretControl {

    private Servo turretServo;

    public double turretAngle;
    public double targetAngle;

    private static final double CENTER_POSITION = 0.813;

    //Turret ratio is 2.75:1
    public void init(HardwareMap hwMap) {

        turretServo = hwMap.get(Servo.class, "turret");

        turretServo.setDirection(Servo.Direction.REVERSE);

        //turretServo.setPosition(CENTER_POSITION);
    }

    // Servo object

    /*
     * Servo tuning values
     *
     * Example:
     * Servo position 0.5 = turret facing forward
     * Servo position 0.0 = full left
     * Servo position 1.0 = full right
     *
     * Adjust these for your robot.
     */

    /*
     * Maximum turret travel in degrees.
     * Example:
     * If turret can rotate +/- 150°
     */
    private static final double MAX_LEFT_DEG = -160;
    private static final double MAX_RIGHT_DEG = 160;
//    private static final double TURRET_ANGLE_MULTIPLIER = 0.38;
    private static final double TURRET_ANGLE_MULTIPLIER = 2.75/3.2;


    public void Turret(Servo turretServo) {
        this.turretServo = turretServo;
    }

    /**
     * Aim at a point on the field.
     *
     * @param robotPose Current pose from Pedro
     */
    public void aimAtPoint(Pose robotPose) {

        double targetX = 57.75;
        double targetY = 0;

        if (robotPose.y() > 70) {
            targetY = 85;
        } else {
            targetY = 55;
        }

        //--------------------------------------------------
        // 1. Calculate vector from robot to target
        //--------------------------------------------------

        double dx = targetX - robotPose.x();
        double dy = targetY - robotPose.y();

        //--------------------------------------------------
        // 2. Get angle from robot to target
        //--------------------------------------------------

        targetAngle =
                Math.toDegrees(Math.atan2(dy, dx));

        //--------------------------------------------------
        // 3. Convert robot heading to degrees
        //--------------------------------------------------

        double robotHeading =
                Math.toDegrees(robotPose.heading());

        //--------------------------------------------------
        // 4. Determine turret angle needed
        //
        // Example:
        // Robot facing 90°
        // Target at 120°
        // Turret turns +30°
        //--------------------------------------------------

        turretAngle = normalizeAngle(
                targetAngle - robotHeading
        );

        //--------------------------------------------------
        // 5. Limit turret motion
        //--------------------------------------------------

        turretAngle = Math.max(
                MAX_LEFT_DEG,
                Math.min(MAX_RIGHT_DEG, turretAngle)
        );

        //--------------------------------------------------
        // 6. Convert angle to servo position
        //--------------------------------------------------

        double servoPosition =
                angleToServoPosition(turretAngle);

        //--------------------------------------------------
        // 7. Command servo
        //--------------------------------------------------

        double correctedPosition = CENTER_POSITION
                + (servoPosition - 0.5)
                * TURRET_ANGLE_MULTIPLIER;

        turretServo.setPosition(
                Math.max(0.0, Math.min(1.0, correctedPosition))
        );
    }

    /**
     * Converts turret angle into servo position.
     */
    private double angleToServoPosition(double angle) {

        double range = MAX_RIGHT_DEG - MAX_LEFT_DEG;

        return (angle - MAX_LEFT_DEG) / range;
    }

    /**
     * Keeps angles between -180 and +180.
     */
    private double normalizeAngle(double angle) {

        while (angle > 180) {
            angle -= 360;
        }

        while (angle < -180) {
            angle += 360;
        }

        return angle;
    }
}

