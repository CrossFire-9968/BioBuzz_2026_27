//package org.firstinspires.ftc.teamcode;
//
//import com.qualcomm.robotcore.eventloop.opmode.OpMode;
//import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//
//@TeleOp(name = "TeleopForCameraStuff", group = "Robot")
//
//public class TeleopForCameraStuff extends OpMode {
//
//    public HiveDetect hiveCapture = new HiveDetect();
//
//    @Override
//    public void init() {
//        hiveCapture.init(hardwareMap);
//
//    }
//    @Override
//    public void loop() {
//        hiveCapture.HiveUpdate();
//        telemetry.addLine(String.format("loop time %6.3f (seconds): ", hiveCapture.dthivelooptime));
//        telemetry.addLine(String.format("Red Scoring State: %s", hiveCapture.hiveState.RedScoring));
//        telemetry.addLine(String.format("Z pos %6.3f (inch) vel %6.3f (inch/second)", hiveCapture.lastZredscoring, hiveCapture.zVelocityRedScoring));
//        telemetry.addLine(String.format("bearing %6.1f (degrees)", hiveCapture.bearingRedScoring));
//        telemetry.addLine(String.format("Red Audience State: %s", hiveCapture.hiveState.RedAudience));
//        telemetry.addLine(String.format("Z pos %6.3f (inch) vel %6.3f (inch/second)", hiveCapture.lastZredaudience, hiveCapture.zVelocityRedAudience));
//        telemetry.addLine(String.format("bearing %6.1f (degrees)", hiveCapture.bearingRedAudience));
//        telemetry.addLine(String.format("Blue Scoring State: %s", hiveCapture.hiveState.BlueScoring));
//        telemetry.addLine(String.format("Z pos %6.3f (inch) vel %6.3f (inch/second)", hiveCapture.lastZbluescoring, hiveCapture.zVelocityBlueScoring));
//        telemetry.addLine(String.format("bearing %6.1f (degrees)", hiveCapture.bearingBlueScoring));
//        telemetry.addLine(String.format("Blue Audience State: %s", hiveCapture.hiveState.BlueAudience));
//        telemetry.addLine(String.format("Z pos %6.3f (inch) vel %6.3f (inch/second)", hiveCapture.lastZblueaudience, hiveCapture.zVelocityBlueAudience));
//        telemetry.addLine(String.format("bearing %6.1f (degrees)", hiveCapture.bearingBlueAudience));
//
//        telemetry.update();
//
//
//
//
//
//
//    }
//
//}
