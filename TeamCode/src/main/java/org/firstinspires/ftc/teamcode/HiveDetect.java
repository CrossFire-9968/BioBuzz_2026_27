//package org.firstinspires.ftc.teamcode;
//
//import com.qualcomm.robotcore.hardware.HardwareMap;
//
//import org.firstinspires.ftc.robotcore.external.hardware.camera.BuiltinCameraDirection;
//import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraCompatibilityManager;
//import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
//import org.firstinspires.ftc.vision.VisionPortal;
//import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
//import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
//import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
//import org.firstinspires.ftc.vision.apriltag.AprilTagSingleDetection;
//
//import java.util.List;
//
//
//public class HiveDetect {
//
//    private static final boolean USE_WEBCAM = true;
//    AprilTagProcessor aprilTag;
//    VisionPortal visionPortal;
//    static final int VENDOR_ID_SUNPLUS_INNOVATION_TECHNOLOGY = 0x1BCF;
//    static final int PRODUCT_ID_ARDUCAM_OV5648 = 0x284C;
//    double dthivelooptime;
//    double minLoopSeconds;
//    double timeoutSeconds;
//    public long lastDectectRedScoring;
//    public long lastDectectRedAudience;
//    public long lastDectectBlueScoring;
//    public long lastDectectBlueAudience;
//    public double RedScoringzVelocity = 0;
//    public double RedAudiencezVelocity = 0;
//    public double BlueScoringzVelocity = 0;
//    public double BlueAudiencezVelocity = 0;
//    private double zVelocity = 0;
//    double zVelocityRedScoring;
//    double zVelocityRedAudience;
//    double zVelocityBlueScoring;
//    double zVelocityBlueAudience;
//    double lastZredscoring;
//    double lastZbluescoring;
//    double lastZredaudience;
//    double lastZblueaudience;
//    double bearingRedScoring;
//    double bearingRedAudience;
//    double bearingBlueScoring;
//    double bearingBlueAudience;
//    double motiontolerance = 1;
//
//    public enum HiveMotion{
//        None,
//        Stationary,
//        Falling,
//        Rising
//    }
//    public class HiveState {
//        public HiveMotion RedScoring =
//                HiveMotion.None;
//        public HiveMotion RedAudience =
//                HiveMotion.None;
//        public HiveMotion BlueScoring =
//                HiveMotion.None;
//        public HiveMotion BlueAudience =
//                HiveMotion.None;
//    }
////    public class MovingAverage {
////        private final double[]
////    samples;
////        private int index = 0;
////        private int count = 0;
////        private double sum = 0;
////
////        public MovingAverage(int windowSize) {
////            samples = new double[windowSize];
////        }
////
////    }
//    public HiveState hiveState = new HiveState();
//
//    public AprilDetectUSB.HiveMotion hiveMotion;
//
//    long lastLoopTime;
//
//    long now;
//
//    public void init(HardwareMap hardwareMap) {
//        CameraCompatibilityManager.getInstance()
//                .addQuirk(
//                        VENDOR_ID_SUNPLUS_INNOVATION_TECHNOLOGY,
//                        PRODUCT_ID_ARDUCAM_OV5648,
//                        CameraCompatibilityManager.Quirk.AVOID_LIB_USB_RESET_DEVICE);
//        initAprilTag(hardwareMap);
//
//        now = System.nanoTime();
//        lastLoopTime = now;
//
//        lastDectectRedScoring = now;
//        lastDectectRedAudience = now;
//        lastDectectBlueScoring = now;
//        lastDectectBlueAudience = now;
//
//        dthivelooptime = (now - lastLoopTime) / 1e9;
//        // Don't Exceed the framerate.
//        // 1 / 30 * 1000 = 33.3
//        minLoopSeconds = 0.035;
//
//        timeoutSeconds = 1;
//    }
//
//    public void HiveUpdate() {
//        now = System.nanoTime();
//
//
//
//        dthivelooptime = (now - lastLoopTime) / 1e9;
//        if (dthivelooptime > minLoopSeconds) {
//            lastLoopTime = now;
//
//            HiveCapture();
//        }
//    }
//    public void HiveCapture() {
//        now = System.nanoTime();
//
//        if (now - lastDectectRedScoring > timeoutSeconds) {
//            lastZredscoring = 0;
//            zVelocityRedScoring = 0;
//            bearingRedScoring = 0;
//        }
//        if (now - lastDectectRedAudience > timeoutSeconds) {
//            lastZredaudience = 0;
//            zVelocityRedAudience = 0;
//            bearingRedAudience = 0;
//        }
//        if (now - lastDectectBlueScoring > timeoutSeconds) {
//            lastZbluescoring = 0;
//            zVelocityBlueScoring = 0;
//            bearingBlueScoring = 0;
//        }
//        if (now - lastDectectBlueAudience > timeoutSeconds) {
//            lastZblueaudience = 0;
//            zVelocityBlueAudience = 0;
//            bearingBlueAudience = 0;
//        }
//
//        hiveState.RedScoring = HiveMotion.None;
//        hiveState.RedAudience= HiveMotion.None;
//        hiveState.BlueScoring = HiveMotion.None;
//        hiveState.BlueAudience = HiveMotion.None;
//        List<AprilTagDetection> currentDetections = aprilTag.getDetections();
//
//        // Step through the list of detections and display info for each one.
//        for (AprilTagDetection detection : currentDetections) {
//            if (detection instanceof AprilTagSingleDetection) {
//                AprilTagSingleDetection singleDet = (AprilTagSingleDetection) detection;
//            }
//            else {
//                AprilTagClusterDetection clusterDet = (AprilTagClusterDetection) detection;
//
//                if (clusterDet.metadata.name == "RED SCORING") {
//                    lastDectectRedScoring = now;
//
//                    zVelocity = zVelocityRedScoring = (lastZredscoring-detection.ftcPose.z)/dthivelooptime;
//                    lastZredscoring = detection.ftcPose.z;
//
//                    if (zVelocity < -motiontolerance) {
//                        hiveState.RedScoring = HiveMotion.Rising;
//                    }
//                    else if (zVelocity > motiontolerance) {
//                        hiveState.RedScoring = HiveMotion.Falling;
//                    }
//                    else {
//                        hiveState.RedScoring = HiveMotion.Stationary;
//                    }
//                    bearingRedScoring = detection.ftcPose.bearing;
//                }
//                if (clusterDet.metadata.name == "RED AUDIENCE"){
//                    lastDectectRedAudience = now;
//
//                    zVelocity = zVelocityRedAudience = (lastZredaudience-detection.ftcPose.z)/dthivelooptime;
//
//                    lastZredaudience = detection.ftcPose.z;
//                    if (zVelocity < -motiontolerance) {
//                        hiveState.RedAudience = HiveMotion.Rising;
//                    }
//                    else if (zVelocity > motiontolerance) {
//                        hiveState.RedAudience = HiveMotion.Falling;
//                    }
//                    else {
//                        hiveState.RedAudience = HiveMotion.Stationary;
//                    }
//                    bearingRedAudience = detection.ftcPose.bearing;
//                }
//                if (clusterDet.metadata.name == "BLUE SCORING") {
//                    lastDectectBlueScoring = now;
//
//                    zVelocity = zVelocityBlueScoring = (lastZbluescoring-detection.ftcPose.z)/dthivelooptime;
//
//                    lastZbluescoring = detection.ftcPose.z;
//                    if (zVelocity < -motiontolerance) {
//                        hiveState.BlueScoring = HiveMotion.Rising;
//                    }
//                    else if (zVelocity > motiontolerance) {
//                        hiveState.BlueScoring = HiveMotion.Falling;
//                    }
//                    else {
//                        hiveState.BlueScoring = HiveMotion.Stationary;
//                    }
//                    bearingBlueScoring = detection.ftcPose.bearing;
//                }
//                if (clusterDet.metadata.name == "BLUE AUDIENCE") {
//                    lastDectectBlueAudience = now;
//
//                    zVelocity = zVelocityBlueAudience = (lastZblueaudience-detection.ftcPose.z)/dthivelooptime;
//
//                    lastZblueaudience = detection.ftcPose.z;
//                    if (zVelocity < -motiontolerance) {
//                        hiveState.BlueAudience = HiveMotion.Rising;
//                    }
//                    else if (zVelocity > motiontolerance) {
//                        hiveState.BlueAudience = HiveMotion.Falling;
//                    }
//                    else {
//                        hiveState.BlueAudience = HiveMotion.Stationary;
//                    }
//                    bearingBlueAudience = detection.ftcPose.bearing;
//                }
//            }
//        }
//
//    }
//    /**
//     * Initialize the AprilTag processor.
//     */
//    private void initAprilTag(HardwareMap hardwareMap) {
//
//        // Create the AprilTag processor.
//        aprilTag = new AprilTagProcessor.Builder()
//
//                // The following default settings are available to un-comment and edit as needed.
//                //.setDrawAxes(true) // Changed in V12.0
//                //.setDrawTagOutline(true)
//                //.setTagFamily(AprilTagProcessor.TagFamily.TAG_36h11)
//                //.setTagLibrary(AprilTagGameDatabase.getCenterStageTagLibrary())
//                //.setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
//                //.setDrawCubeProjection(false)
//
//                // == CAMERA CALIBRATION ==
//                // If you do not manually specify calibration parameters, the SDK will attempt
//                // to load a predefined calibration for your camera.
//                //.setLensIntrinsics(578.272, 578.272, 402.145, 221.506)
//                // ... these parameters are fx, fy, cx, cy.
//
//                .build();
//
//        // Adjust Image Decimation to trade-off detection-range for detection-rate.
//        // eg: Some typical detection data using a Logitech C920 WebCam
//        // Decimation = 1 ..  Detect 2" Tag from 10 feet away at 10 Frames per second
//        // Decimation = 2 ..  Detect 2" Tag from 6  feet away at 22 Frames per second
//        // Decimation = 3 ..  Detect 2" Tag from 4  feet away at 30 Frames Per Second (default)
//        // Decimation = 3 ..  Detect 5" Tag from 10 feet away at 30 Frames Per Second (default)
//        // Note: Decimation can be changed on-the-fly to adapt during a match.
//        //aprilTag.setDecimation(3);
//
//        // Create the vision portal by using a builder.
//        VisionPortal.Builder builder = new VisionPortal.Builder();
//
//        // Set the camera (webcam vs. built-in RC phone camera).
//        if (USE_WEBCAM) {
//            builder.setCamera(hardwareMap.get(WebcamName.class, "Webcam 1"));
//        } else {
//            builder.setCamera(BuiltinCameraDirection.BACK);
//        }
//
//        // Choose a camera resolution. Not all cameras support all resolutions.
//        //builder.setCameraResolution(new Size(640, 480));
//
//        // Enable the RC preview (LiveView).  Set "false" to omit camera monitoring.
//        //builder.enableLiveView(true);
//
//        // Set the stream format; MJPEG uses less bandwidth than default YUY2.
//        //builder.setStreamFormat(VisionPortal.StreamFormat.YUY2);
//
//        // Choose whether or not LiveView stops if no processors are enabled.
//        // If set "true", monitor shows solid orange screen if no processors enabled.
//        // If set "false", monitor shows camera view without annotations.
//        //builder.setAutoStopLiveView(false);
//
//        // Set and enable the processor.
//        builder.addProcessor(aprilTag);
//
//        // Build the Vision Portal, using the above settings.
//        visionPortal = builder.build();
//
//        // Disable or re-enable the aprilTag processor at any time.
//        //visionPortal.setProcessorEnabled(aprilTag, true);
//
//    }   // end method initAprilTag()
//
//}