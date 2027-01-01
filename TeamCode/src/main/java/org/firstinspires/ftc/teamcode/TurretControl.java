package org.firstinspires.ftc.teamcode;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

public class TurretControl {

    private Servo turretServo;

    public double turretAngle;
    public double targetAngle;
    public double relativeAngle;
    public double servoPosition;
    public boolean inDeadZone;

    public double TURRET_OFFSET_DEG = 125;

    private static final double MAX_LEFT_DEG = -160;
    private static final double MAX_RIGHT_DEG = 160;

    private static final double TURRET_ANGLE_MULTIPLIER =
            2.75 / 3.2 * 0.83;

    public void init(HardwareMap hwMap) {

        turretServo = hwMap.get(Servo.class, "turret");

        turretServo.setDirection(Servo.Direction.REVERSE);
    }

    public void Turret(Servo turretServo) {
        this.turretServo = turretServo;
    }

    /**
     * Aim at a point on the field.
     *
     * @param robotPose Current pose from Pedro
     */
    public void aimAtPoint(Pose robotPose, boolean isAuto) {

        double targetX;
        double targetY;

        if (robotPose.y() > 70) {

            if (isAuto) {
                targetX = 49;
                targetY = 85;
            } else {
                targetX = 58;
                targetY = 85;
            }

        } else {

            if (isAuto) {
                targetX = 41;
                targetY = 55;
            } else {
                targetX = 45;
                targetY = 55;
            }
        }

        // Calculate vector from robot to hive
        double dx = targetX - robotPose.x();
        double dy = targetY - robotPose.y();

        // Calculate vector from robot to hive

        // Calculate absolute target angle
        targetAngle = Math.toDegrees(
                Math.atan2(dy, dx)
        );

        // Convert robot heading to degrees
        double robotHeading = Math.toDegrees(
                robotPose.heading()
        );

        // Calculate robot-relative target angle
        relativeAngle = normalizeAngle(
                targetAngle - robotHeading
        );

        // Apply working turret calibration

        turretAngle = normalizeAngle(
                relativeAngle
                        + TURRET_OFFSET_DEG
                        //+ sideCorrection
        );
        // Check limits in the calibrated servo reference frame
        inDeadZone =
                turretAngle < MAX_LEFT_DEG ||
                        turretAngle > MAX_RIGHT_DEG;

        // Hold the previous position inside the dead zone
        if (inDeadZone) {
            return;
        }

        // Convert turret angle to servo position
        servoPosition =
                angleToServoPosition(turretAngle)
                        * TURRET_ANGLE_MULTIPLIER;

        // Restrict servo commands to valid positions
        servoPosition = Math.max(
                0.0,
                Math.min(1.0, servoPosition)
        );

        // Command turret
        turretServo.setPosition(servoPosition);
    }

    /**
     * Convert turret angle into servo position.
     */
    private double angleToServoPosition(double angle) {

        double range = MAX_RIGHT_DEG - MAX_LEFT_DEG;

        return (angle - MAX_LEFT_DEG) / range;
    }

    /**
     * Normalize angles between -180 and +180 degrees.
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

    public void lockdown(){
        turretServo.setPosition(0);
    }
}