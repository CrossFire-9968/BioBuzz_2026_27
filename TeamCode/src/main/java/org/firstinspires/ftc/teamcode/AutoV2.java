package org.firstinspires.ftc.teamcode;




import static com.pedropathing.api.Paths.curve;
import static com.pedropathing.api.Paths.line;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.deadline;
import static com.pedropathing.ivy.groups.Groups.parallel;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import static com.pedropathing.ivy.pedro.PedroCommands.hold;


import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.interpolator.Interpolator;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;




import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import static com.pedropathing.ivy.commands.Commands.instant;


//@Configurable
@Autonomous(name = "AutoV2")
public class AutoV2 extends OpMode {


    // Establishes classes:
    //public PIDController pidcontroller = new PIDController();
    public BrannonQuickLauncher brannonQuickLauncher = new BrannonQuickLauncher();
    public TurretControl turretControl = new TurretControl();
    private String debugStep = "NOT STARTED";
    public Intake intake = new Intake();
    public Launcher launcher = new Launcher();
    public HiveDetect hiveCapture = new HiveDetect();
    double advanceAmount = 1;
    double waitTillAtag = 1000;
    double launchTime = 3000;
    double IntakeCount = 0;
    private Command activeAutoCommand;
    private boolean nextSegmentRequested = false;
    private boolean switchAfterIntake = false;
    private boolean hiveFallingDetected = false;




    //tries to fix path inconsistency
    private Command followFully(Path path) {
        return Command.build()
                .setStart(() -> follower.follow(path))
                .setDone(() -> !follower.following());
    }




    //Swaps Launching Poses

    private void swapLaunchingPoses() {

        Pose temp = LaunchingPose;
        LaunchingPose = LaunchingPose2;
        LaunchingPose2 = temp;

        Pose temp2 = SCCP1;
        SCCP1 = SCCP2;
        SCCP2 = temp2;

        // Switch the targeted hive
        if (hiveSide.equals("Scoring")) {
            hiveSide = "Audience";
        } else {
            hiveSide = "Scoring";
        }

        currentHive = locationSelected + hiveSide;

        // Reset detection for the new hive
        hiveFallingDetected = false;
        advanceAmount = 1;
    }



    //Case change logic
    private void changeSegment(AutoSegment next) {
        autoSegment = next;
        nextSegmentRequested = true;
    }


    private void changeCycle(
            CycleState nextCycle,
            AutoSegment nextSegment) {

        launchesThisCycle = 0;
        hiveFallingDetected = false;
        advanceAmount = 1;

        cycleState = nextCycle;
        changeSegment(nextSegment);
    }




//    private void decideNextSegment() {
//
//        if (advanceAmount == 1) {
//            changeSegment(AutoSegment.IntakeHP);
//        }
//        else {
//            changeCycle(CycleState.Cycle2, AutoSegment.Launch);
//        }
//    }

    private boolean partnerIntakeAllowed() {
        return location == AutoStartLocation.Red
                && alliance == Alliance.HiveUp;
    }

    private boolean partnerIntakeAvailable(CycleState cycle) {
        return partnerIntakeAllowed()
                && cycle == CycleState.Cycle2
                && partnerIntakeState == PartnerIntakeState.UNUSED;
    }


    private AutoSegment availableIntake() {

        if (cycleState == CycleState.Cycle1) {

            if (humanPlayerIntake == HumanPlayerIntake.UNUSED)
                return AutoSegment.IntakeHP;

            if (closeFlowerIntake == CloseFlowerIntake.UNUSED)
                return AutoSegment.IntakeNLZFlower;

            if (farFlowerIntake == FarFlowerIntake.UNUSED)
                return AutoSegment.IntakeLZFlower;

        } else if (cycleState == CycleState.Cycle2) {

            if (humanPlayerIntake == HumanPlayerIntake.UNUSED)
                return AutoSegment.IntakeHP;

            // RED ALLIANCE PARTNER INTAKE
            if (partnerIntakeAvailable(cycleState))
                return AutoSegment.IntakePartner;

            if (farFlowerIntake == FarFlowerIntake.UNUSED)
                return AutoSegment.IntakeLZFlower;

            if (closeFlowerIntake == CloseFlowerIntake.UNUSED)
                return AutoSegment.IntakeNLZFlower;

        } else if (cycleState == CycleState.Cycle3) {

            if (closeFlowerIntake == CloseFlowerIntake.UNUSED)
                return AutoSegment.IntakeNLZFlower;

            if (farFlowerIntake == FarFlowerIntake.UNUSED)
                return AutoSegment.IntakeLZFlower;

            if (humanPlayerIntake == HumanPlayerIntake.UNUSED)
                return AutoSegment.IntakeHP;
        }

        return null;
    }



    // Switch to the existing fixed-count autonomous if vision is unavailable.
    private void disableATagForCameraFailure(String reason) {
        useATag = false;
        cameraReady = false;
        hiveFallingDetected = false;
        cameraStatus = "ATAG fallback: " + reason;
        // Do not reopen a failed VisionPortal during this OpMode.
        // The FTC SDK automatically tears down the portal when the OpMode ends.
    }

    // Called only when the driver selects Enable ATAG during INIT.
    private void initOptionalCamera() {
        if (!useATag) return;

        try {
            // Hardware configuration alone does not prove the webcam is plugged in.
            hiveWebcam = hardwareMap.get(WebcamName.class, CAMERA_NAME);
            if (hiveWebcam == null || !hiveWebcam.isAttached()) {
                disableATagForCameraFailure("Webcam unplugged");
                return;
            }

            // Reuse a portal if INIT selections were reset. Do not rebuild it.
            if (!cameraOpenAttempted) {
                cameraOpenAttempted = true;
                cameraOpenStarted = System.nanoTime();
                hiveCapture.init(hardwareMap);
            }

            updateCameraStatus(false);
        } catch (RuntimeException e) {
            disableATagForCameraFailure("Initialization failed: " + e.getClass().getSimpleName());
        }
    }

    // Nonblocking readiness check in INIT and during autonomous.
    // At PLAY, use the fixed routine if the webcam is not yet streaming.
    private void updateCameraStatus(boolean requireStreaming) {
        if (!useATag) return;

        try {
            long now = System.nanoTime();
            if (hiveWebcam == null || hiveCapture.visionPortal == null) {
                disableATagForCameraFailure("Camera not initialized");
                return;
            }

            if (lastCameraUsbCheck == 0 || now - lastCameraUsbCheck >= CAMERA_USB_CHECK_NS) {
                lastCameraUsbCheck = now;
                if (!hiveWebcam.isAttached()) {
                    disableATagForCameraFailure("Webcam disconnected");
                    return;
                }
            }

            VisionPortal.CameraState state = hiveCapture.visionPortal.getCameraState();
            if (state == VisionPortal.CameraState.STREAMING) {
                cameraReady = true;
                cameraStatus = "Streaming";
            } else if (state == VisionPortal.CameraState.ERROR ||
                    state == VisionPortal.CameraState.CAMERA_DEVICE_CLOSED ||
                    state == VisionPortal.CameraState.CLOSING_CAMERA_DEVICE) {
                disableATagForCameraFailure("Camera state: " + state);
            } else if (requireStreaming || now - cameraOpenStarted >= CAMERA_OPEN_TIMEOUT_NS) {
                disableATagForCameraFailure("Camera not streaming: " + state);
            } else {
                cameraReady = false;
                cameraStatus = "Starting camera: " + state;
            }
        } catch (RuntimeException e) {
            disableATagForCameraFailure("Camera check failed: " + e.getClass().getSimpleName());
        }
    }

    private HiveDetect.HiveMotion getCurrentHiveMotion() {
        if (!useATag || !cameraReady || hiveCapture.hiveState == null) {
            return HiveDetect.HiveMotion.None;
        }

        switch (currentHive) {

            case "RedScoring":
                return hiveCapture.hiveState.RedScoring;

            case "RedAudience":
                return hiveCapture.hiveState.RedAudience;

            case "BlueScoring":
                return hiveCapture.hiveState.BlueScoring;

            case "BlueAudience":
                return hiveCapture.hiveState.BlueAudience;

            default:
                return HiveDetect.HiveMotion.None;
        }
    }

    private void checkHiveBeforeLaunch() {

        if (!useATag) {
            advanceAmount = 1;
            changeSegment(AutoSegment.Launch);
            return;
        }

        HiveDetect.HiveMotion motion = getCurrentHiveMotion();

        if (motion == HiveDetect.HiveMotion.Rising) {

            // Stay in CheckHive and check again
            debugStep = "WAITING FOR HIVE TO RISE";
            changeSegment(AutoSegment.CheckHive);

        } else if (motion == HiveDetect.HiveMotion.Falling
                || hiveFallingDetected) {

            advanceAmount = 2;
            switchAfterIntake = false;

            if (cycleState == CycleState.Cycle3) {
                changeSegment(AutoSegment.Park);
            } else {
                changeSegment(AutoSegment.SwitchSide);
            }

        } else if (motion == HiveDetect.HiveMotion.Stationary) {

            advanceAmount = 1;
            changeSegment(AutoSegment.Launch);

        } else {

            // AprilTag not detected; check again
            debugStep = "WAITING FOR APRILTAG";
            changeSegment(AutoSegment.CheckHive);
        }
    }


    private void decideNextIntake() {

        // Count completed launching sequences
        launchesThisCycle++;

        if (!useATag) {

            // Fixed autonomous progression
            if (cycleState == CycleState.Cycle1) {

                advanceAmount = launchesThisCycle >= 1 ? 2 : 1;

            } else if (cycleState == CycleState.Cycle2) {

                if (launchesThisCycle >= 3) {
                    changeSegment(AutoSegment.Park);
                    return;
                }

                advanceAmount = 1;
            }

        } else {

            // AprilTag-based progression
            advanceAmount = hiveFallingDetected ? 2 : 1;
        }

        // Cycle 3 has no fourth cycle
        if (cycleState == CycleState.Cycle3 && advanceAmount != 1) {
            changeSegment(AutoSegment.Park);
            return;
        }

        AutoSegment nextIntake = availableIntake();

        if (nextIntake == null) {
            switchAfterIntake = false;

            if (cycleState == CycleState.Cycle1
                    && advanceAmount != 1
                    && partnerIntakeAvailable(CycleState.Cycle2)) {

                changeSegment(AutoSegment.SwitchSide);

            } else {
                changeSegment(AutoSegment.Park);
            }

            return;
        }

        if (advanceAmount != 1) {

            if (nextIntake != null) {

                switchAfterIntake = true;
                changeSegment(nextIntake);

            } else {

                switchAfterIntake = false;
                changeSegment(AutoSegment.SwitchSide);
            }

        } else {

            switchAfterIntake = false;

            changeSegment(nextIntake != null
                    ? nextIntake : AutoSegment.Park);
        }
    }




    private void onIntakeFinished() {
        if (switchAfterIntake && cycleState != CycleState.Cycle3) {
            switchAfterIntake = false;
            changeSegment(AutoSegment.SwitchSide);
        } else {
            switchAfterIntake = false;
            changeSegment(AutoSegment.CheckHive);
        }
    }


    private void decideIntakeOrLaunchAfterSideSwitch(CycleState nextCycle) {


        // If we already have balls, launch immediately.
        if (intakeState == IntakeState.ElementsContained) {
            changeCycle(nextCycle, AutoSegment.CheckHive);
            return;
        }


        // Otherwise, we need to find an available intake.
        if (nextCycle == CycleState.Cycle2) {

            if (partnerIntakeAvailable(nextCycle)) {

                changeCycle(nextCycle, AutoSegment.IntakePartner);

            } else if (humanPlayerIntake == HumanPlayerIntake.UNUSED) {

                changeCycle(nextCycle, AutoSegment.IntakeHP);


            } else if (farFlowerIntake == FarFlowerIntake.UNUSED) {
                changeCycle(nextCycle, AutoSegment.IntakeLZFlower);


            } else if (closeFlowerIntake == CloseFlowerIntake.UNUSED) {
                changeCycle(nextCycle, AutoSegment.IntakeNLZFlower);


            } else {
                changeCycle(nextCycle, AutoSegment.Park);
            }


        } else if (nextCycle == CycleState.Cycle3) {


            if (closeFlowerIntake == CloseFlowerIntake.UNUSED) {
                changeCycle(nextCycle, AutoSegment.IntakeNLZFlower);


            } else if (farFlowerIntake == FarFlowerIntake.UNUSED) {
                changeCycle(nextCycle, AutoSegment.IntakeLZFlower);


            } else if (humanPlayerIntake == HumanPlayerIntake.UNUSED) {
                changeCycle(nextCycle, AutoSegment.IntakeHP);


            } else {
                changeCycle(nextCycle, AutoSegment.Park);
            }
        }
    }


    // Establishes state machine:
    public enum CycleState {
        Cycle1,
        Cycle2,
        Cycle3
    }


    public enum AutoSegment {
        LeavePark,
        CheckHive,
        Launch,
        IntakeHP,
        IntakePartner,
        IntakeNLZFlower,
        IntakeLZFlower,
        SwitchSide,
        Park
    }


    public CycleState cycleState = CycleState.Cycle1;
    public AutoSegment autoSegment = AutoSegment.LeavePark;


// Naming Conventions:
    // LZ: The side of the field containing the "loading zone".
    // NLZ: The side of the field not containing the "loading zone".
    // CP: Control point.


    // Poses:
    // Initialize poses:
    public Constants constants = new Constants();
    private final PoseFactory poseFactory = PoseFactory.degrees();




    private Pose StartingPose = null;
    private Pose LaunchingPose = null;
    private Pose LaunchingPose2 = null;


    // Start poses:
    private Pose NLZstartPosePrimary = poseFactory.of(36.8, 5.8,  180);
    private Pose NLZstartPoseSecondary = poseFactory.of(33.9378, 8.7899, 90);
    private Pose LZstartPosePrimary = poseFactory.of(72.6809, 27.9969, 90);
    private Pose LZstartPoseSecondary = poseFactory.of(33.4306, 133.0461, 270);




    // NLZ specific poses:
    private Pose HPintake = poseFactory.of(9.4, 4, 180);
    private Pose NLZFlower = poseFactory.of(41, 46.3227, 180);
    private Pose NLZLaunchPoseSecondary = poseFactory.of(42.5077, 16.6774, 90);
    private Pose NLZLaunchPosePrimary = poseFactory.of(55, 35,270);




    // LZ specific poses:
    private Pose LZLaunchPoseSecondary = poseFactory.of(120, 120, 315);
    private Pose LZLaunchPosePrimary = poseFactory.of(35, 106.5, 90);
    private Pose LZFlower = poseFactory.of(36, 114.4, 90);
    private Pose PartnerIntake = poseFactory.of(23, 118.3, 90);
    private Pose BeforeLZLaunchPose = poseFactory.of(55, 115, 270);




    // General poses:
    private Pose Park = poseFactory.of(16, 92.926, 180);
    private Pose LZPark = poseFactory.of(46.72, 123.5, 180);




    // Control points:
    private Pose ParkCP = poseFactory.of(25, 40, 180);
    private Pose LZParkCP1 = poseFactory.of(44.7, 79.23, 90);
    private Pose LZParkCP2 = poseFactory.of(28.32, 129.99, 180);
    private Pose startPoseCP = poseFactory.of(5.7094, 73.2003, 180);
    private Pose SwitchSideCP = poseFactory.of(83, 120, 270);
    private Pose LZLaunchPosePrimary_LZFlower_CP = poseFactory.of(45.1712, 110.954, 90);
    private Pose LZLaunchPosePrimary_HPIntake_CP = poseFactory.of(52.6482, 4.0845, 180);
    private Pose LZLaunchPosePrimary_HPIntake_CP2 = poseFactory.of(0, 141.5, 180);
    private Pose LZLaunchPosePrimary_NLZFlower_CP1 = poseFactory.of(7.8399, 125.5386, 270);
    private Pose LZLaunchPosePrimary_NLZFlower_CP2 = poseFactory.of(47.9496, 38.7858, 180);
    private Pose LZLaunchPoseSecondary_LZFlower_CP = poseFactory.of(46.9151, 111.7013, 90);
    private Pose NLZLaunchPosePrimary_NLZFlower_CP = poseFactory.of(24, 4, 180);
    private Pose NLZLaunchPosePrimary_LZFlower_CP = poseFactory.of(62.98, 101.3146, 90);
    private Pose NLZLaunchPoseSecondary_NLZFlower_CP = poseFactory.of(36.7012, 40.9513, 180);
    private Pose NLZLaunchPosePrimary_HPintake_CP = poseFactory.of(26, 5, 180);
    private Pose LZLaunchPoseSecondary_HPIntake_CP = poseFactory.of(40.6105, 3.2279, 180);
    private Pose LZLaunchPoseSecondary_NLZFlower_CP1 = poseFactory.of(38.2093, 45.4206, 90);
    private Pose NLZLaunchPoseSecondary_HPintake_CP = poseFactory.of(34.9573, 5.8255, 180);
    private Pose NLZLaunchPoseSecondary_LZLaunchPoseSecondary_CP = poseFactory.of(8.0774, 70.0668, 90);
    private Pose NLZLaunchPoseSecondary_LZLaunchPosePrimary_CP = poseFactory.of(61.8373, 20.0262, 90);
    private Pose NLZLaunchPosePrimary_LZLaunchPoseSecondary_CP = poseFactory.of(29.0404, 32.3673, 90);
    private Pose LZFlowerCP = poseFactory.of(35, 90, 90);
    private Pose PartnerIntakeCP = poseFactory.of(25, 100, 90);

    private Pose SwitchSidesCp1 = poseFactory.of(131.6524, 24.9164, 90);
    private Pose SwitchSidesCp2 = poseFactory.of(4.0257, 114.158, 90);
    private Pose SCCP1 = SwitchSidesCp1;
    private Pose SCCP2 = SwitchSidesCp2;




    // Copy and paste for new pose (convenient)
    //private Pose  = poseFactory.of();




    //Paths: Defining the actual interpolations from position to positon.
    // Leaving start positions:
    // Leaving start positions
    Path StartingPose_LaunchingPose() {
        return line(StartingPose, LaunchingPose).linear(StartingPose, LaunchingPose);
    }

    Path firstStartingPose_LaunchingPose() {
        return line(StartingPose, StartingPose).linear(StartingPose, StartingPose);
    }




    //NLZ Cycles:
    //Primary:
    //Intakes:
    Path NLZLaunchingPose_HPIntake1() {
        return line(LaunchingPose, NLZLaunchPosePrimary_HPintake_CP).linear(LaunchingPose, NLZLaunchPosePrimary_HPintake_CP);

    }

    Path NLZLaunchingPose_HPIntake2() {
        return line(NLZLaunchPosePrimary_HPintake_CP, HPintake).linear(NLZLaunchPosePrimary_HPintake_CP, HPintake);

    }
    Path NLZLaunchingPose_NLZFlower() {
        return curve(LaunchingPose, NLZLaunchPosePrimary_NLZFlower_CP, NLZFlower).heading(Interpolator.piecewise().until(0.5,Interpolator.linear(LaunchingPose, NLZLaunchPosePrimary_NLZFlower_CP)).until(1,Interpolator.linear(NLZLaunchPosePrimary_NLZFlower_CP, NLZFlower)));
    }
    Path NLZLaunchingPose_LZFlower() {
        return curve(LaunchingPose, NLZLaunchPosePrimary_LZFlower_CP, LZFlower).linear(LaunchingPose, LZFlower);
    }




    //Returns:
    Path HPIntake_NLZLaunchingPose() {
        return line(HPintake, LaunchingPose).linear(HPintake,LaunchingPose);
    }
    Path NLZFlower_NLZLaunchingPose() {
        return curve(NLZFlower, NLZLaunchPosePrimary_NLZFlower_CP,LaunchingPose).heading(Interpolator.piecewise().until(0.5,Interpolator.linear(NLZFlower, NLZLaunchPosePrimary_NLZFlower_CP)).until(1,Interpolator.linear(NLZLaunchPosePrimary_NLZFlower_CP,LaunchingPose)));
    }
    Path LZFlower_NLZLaunchingPose() {
        return curve(LZFlower, NLZLaunchPosePrimary_LZFlower_CP,LaunchingPose).linear(LZFlower,LaunchingPose);
    }




    //LZ Cycles:
    //Primary:
    //Intakes:
    Path LZLaunchingPose_HPIntake() {
        return curve(LaunchingPose, LZLaunchPosePrimary_HPIntake_CP,LZLaunchPosePrimary_HPIntake_CP2, HPintake).linear(LaunchingPose, HPintake);
    }
    Path LZLaunchingPose_NLZFlower() {
        return curve(LaunchingPose,LZLaunchPosePrimary_NLZFlower_CP1,LZLaunchPosePrimary_NLZFlower_CP2 , NLZFlower).heading(Interpolator.piecewise().until(0.5,Interpolator.linear(LaunchingPose,LZLaunchPosePrimary_NLZFlower_CP1)).until(1,Interpolator.linear(LZLaunchPosePrimary_NLZFlower_CP1, NLZFlower)));
    }
    Path LZLaunchingPose_PartnerIntake(){
        return curve(LaunchingPose,PartnerIntakeCP, PartnerIntake).linear(LaunchingPose, PartnerIntake);
    }
    Path LZLaunchingPose_LZFlower() {
        return line(LaunchingPose,LZFlower).linear(LaunchingPose, LZFlower);
    }




    //Returns:
    Path HPIntake_LZLaunchingPose() {
        return curve(HPintake, LZLaunchPosePrimary_HPIntake_CP, LaunchingPose).heading(Interpolator.piecewise().until(0.25,Interpolator.linear(HPintake, LZLaunchPosePrimary_HPIntake_CP)).until(1,Interpolator.linear(LZLaunchPosePrimary_HPIntake_CP, LaunchingPose)));
    }
    Path NLZFlower_LZLaunchingPose() {
        return curve(
                NLZFlower, LZLaunchPosePrimary_NLZFlower_CP2, LZLaunchPosePrimary_NLZFlower_CP1, LaunchingPose).linear(NLZFlower, LaunchingPose);
    }
    Path PartnerIntake_LZLaunchingPose(){
        return curve(PartnerIntake,PartnerIntakeCP,LaunchingPose ).linear(PartnerIntake,LaunchingPose);
    }
    Path LZFlower_LZLaunchingPose() {
        return line(LZFlower, LaunchingPose).linear(LZFlower, LaunchingPose);
    }



    //Parks:
    Path NLZLaunchingPose_Park() {
        return curve(LaunchingPose,ParkCP,Park).heading(Interpolator.piecewise().until(0.75,Interpolator.linear(LaunchingPose,ParkCP)).until(1,Interpolator.linear(ParkCP, Park)));
    }
    Path LZLaunchingPose_Park() {
        return curve(LaunchingPose,LZParkCP1,Park).linear(LaunchingPose,Park);
    }




    //Switch Sides:
    Path FirstSwitchSide1() {
        return line(LaunchingPose, BeforeLZLaunchPose).linear(LaunchingPose, BeforeLZLaunchPose);
    }

    Path FirstSwitchSide2() {
        return line(BeforeLZLaunchPose,LaunchingPose2).linear(BeforeLZLaunchPose,LaunchingPose2);
    }

    Path SwitchSides() {
        return curve(LaunchingPose, SwitchSideCP,LaunchingPose2).linear(LaunchingPose,LaunchingPose2);
    }


    //General Variables;
    // Numeric variables:
    public double timeToWaitAfterLaunch = 1000;
    public double timeToWaitBeforeLaunch = 1000;




    // Set enums so that we can select Position:
    public enum Alliance {HiveUp, HiveDown, UNKNOWN}
    public enum AutoStartLocation {Red, Blue, UNKNOWN}
    public enum StartPose {Primary, Secondary, Unknown}
    public enum LaunchPose {Primary, Secondary, Unknown}
    public enum HumanPlayerIntake {UNUSED,USED,UNKNOWN}
    public enum CloseFlowerIntake {UNUSED,USED,UNKNOWN}
    public enum FarFlowerIntake {UNUSED,USED,UNKNOWN}
    public enum PartnerIntakeState {UNUSED,USED,UNKNOWN}
    public enum IntakeState {ElementsContained, NoElements}



    // Establish variables to interface with the enums:
    public Alliance alliance = Alliance.UNKNOWN;
    public AutoStartLocation location = AutoStartLocation.UNKNOWN;
    public StartPose startpose = StartPose.Unknown;
    public LaunchPose launchpose = LaunchPose.Unknown;
    public HumanPlayerIntake humanPlayerIntake = HumanPlayerIntake.UNKNOWN;
    public CloseFlowerIntake closeFlowerIntake = CloseFlowerIntake.UNKNOWN;
    public FarFlowerIntake farFlowerIntake = FarFlowerIntake.UNKNOWN;
    public PartnerIntakeState partnerIntakeState = PartnerIntakeState.UNKNOWN;
    public IntakeState intakeState = IntakeState.ElementsContained;




    // Misc:
    private boolean useATag = true;
    private boolean aTagSelected = false;

    // Camera is optional. Never open it when ATAG is disabled.
    private static final String CAMERA_NAME = "Webcam 1";
    private static final long CAMERA_OPEN_TIMEOUT_NS = 4_000_000_000L;
    private static final long CAMERA_USB_CHECK_NS = 250_000_000L;
    private WebcamName hiveWebcam;
    private boolean cameraOpenAttempted = false;
    private boolean cameraReady = false;
    private long cameraOpenStarted = 0;
    private long lastCameraUsbCheck = 0;
    private String cameraStatus = "Not selected";
    private int launchesThisCycle = 0;
    boolean runBuild = false;
    public static String allianceSelected = "";
    public static String locationSelected = "";
    public static String startposeSelected = "";
    public static String launchposeSelected = "";
    public static String humanplayerintakeselected = "";
    public static String closeflowerintakeselected = "";
    public static String farflowerintakeselected = "";
    public static String partnerintakeselected = "";
    String currentHive = "";
    String hiveSide = "";


    private Follower follower;


    //Robot's Current pose:
    Pose currentPose;




    // Pedro commands:
    Command setIntake = instant(() ->intake.intake());

    Command launchSpoolHigh = instant(() ->launcher.SpoolUpAndLaunch(165));

    Command launchSpoolLow = instant(() ->launcher.SpoolUpAndLaunch(149));

    Command startThroughput = instant(() ->intake.launch());

    Command stopThroughput = instant(() ->intake.stoptake());


    Command intakeOff = instant(() ->intake.stoptake());


    Command setIntakeFlower = sequential(
            instant(() -> intake.intake()),
            waitMs(1500)
    );

    Command intakeForTime(double milliseconds) {
        return sequential(
                instant(() -> intake.intake()),
                waitMs(milliseconds),
                instant(() -> intake.stoptake())
        );
    }

    Command centerTurret = instant(() ->turretControl.lockdown());

    Command flowerIntakeDown = instant(() -> intake.PositionDeployed());
    Command flowerIntakeStorage = instant(() -> intake.PositionStorage());



    Command flowerIntakeUp = instant(() -> intake.PositionHome());

    Command MarkOffHPIntake = instant(() -> humanPlayerIntake = HumanPlayerIntake.USED);


    Command MarkOffNLZFlowerIntake = instant(() -> closeFlowerIntake = CloseFlowerIntake.USED);


    Command MarkOffLZFlowerIntake = instant(() -> farFlowerIntake = FarFlowerIntake.USED);

    Command MarkOffPartnerIntake = instant(() -> partnerIntakeState = PartnerIntakeState.USED);








    // AutoRoutine: combines path following and action commands into a cohesive auto.
    private Command autoRoutine() {
        if (alliance == Alliance.HiveUp) {
            switch (cycleState) {
                case Cycle1:
                    switch (autoSegment) {
                        case LeavePark:
                            return sequential(
                                    instant(() -> debugStep = "SPOOLING"),
                                    launchSpoolHigh,
                                    instant(() -> debugStep = "FOLLOWING FIRST PATH"),
                                    //follow(follower, StartingPose_LaunchingPose()),
                                    instant(() -> {
                                        debugStep = "FIRST PATH COMPLETE";
                                        changeSegment(AutoSegment.CheckHive);
                                    })
                            );
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    flowerIntakeUp,
                                    waitMs(2500),
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    launchSpoolLow,
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );


                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.5)),
                                    deadline(
                                            waitMs(1100),
                                            instant (() -> intake.intake()),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> follower.stop()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );


                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_LZFlower()),
                                    setIntakeFlower,
                                    follow(follower, LZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );


                        case SwitchSide:
                            return sequential(
                                    follow(follower, FirstSwitchSide1()),
                                    follow(follower, FirstSwitchSide2()),
                                    instant(() -> swapLaunchingPoses()),
                                    instant(() -> decideIntakeOrLaunchAfterSideSwitch(
                                            CycleState.Cycle2
                                    ))

                            );


                        case Park:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_Park())
                                    //spoolOff
                            );


                    }
                    break;




                case Cycle2:
                    switch (autoSegment) {
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    centerTurret,
                                    flowerIntakeUp,
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );
                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    waitMs(600),
                                    deadline(
                                            waitMs(2000),
                                            setIntakeFlower,
                                            follow(follower, LZLaunchingPose_LZFlower())
                                    ),
                                    follow(follower, LZFlower_LZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );

                        case IntakePartner:
                            return sequential(
                                    flowerIntakeUp,
                                    setIntake,
                                    follow(follower, LZLaunchingPose_PartnerIntake()),
                                    follow(follower, PartnerIntake_LZLaunchingPose()),
                                    intakeOff,
                                    MarkOffPartnerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );

                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, LZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_LZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.23)),
                                    parallel(
                                            intakeForTime(1500),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case Park:
                            return sequential(
                                    flowerIntakeStorage,
                                    follow(follower, LZLaunchingPose_Park())
                                    //spoolOff
                            );


                        case SwitchSide:
                            return sequential(
                                    follow(follower, SwitchSides()),
                                    instant(() -> swapLaunchingPoses()),
                                    instant(() -> decideIntakeOrLaunchAfterSideSwitch(
                                            CycleState.Cycle3
                                    ))
                            );
                    }
                    break;




                case Cycle3:
                    switch (autoSegment) {
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    centerTurret,
                                    flowerIntakeUp,
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );
                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_LZFlower()),
                                    setIntakeFlower,
                                    follow(follower, LZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.23)),
                                    parallel(
                                            intakeForTime(1500),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case Park:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_Park())
                                    //spoolOff
                            );
                    }
                    break;
            }
        }




        if (alliance == Alliance.HiveDown) {
            switch (cycleState){
                case Cycle1:
                    switch (autoSegment) {
                        case LeavePark:
                            return sequential(
                                    instant(() -> debugStep = "SPOOLING"),
                                    launchSpoolLow,


                                    instant(() -> debugStep = "FOLLOWING FIRST PATH"),
                                    follow(follower, StartingPose_LaunchingPose()),


                                    instant(() -> {
                                        debugStep = "FIRST PATH COMPLETE";
                                        changeSegment(AutoSegment.CheckHive);
                                    })
                            );
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    centerTurret,
                                    flowerIntakeUp,
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );
                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, LZLaunchingPose_LZFlower()),
                                    setIntakeFlower,
                                    follow(follower, LZFlower_LZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, LZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_LZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.23)),
                                    parallel(
                                            intakeForTime(1500),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case Park:
                            return sequential(
                                    follow(follower, LZLaunchingPose_Park())
                                    //spoolOff
                            );


                        case SwitchSide:
                            return sequential(
                                    follow(follower, SwitchSides()),
                                    instant(() -> swapLaunchingPoses()),
                                    instant(() -> decideIntakeOrLaunchAfterSideSwitch(
                                            CycleState.Cycle2
                                    ))
                            );
                    }
                    break;


                case Cycle2:
                    switch (autoSegment) {
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    centerTurret,
                                    flowerIntakeUp,
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );
                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_LZFlower()),
                                    setIntakeFlower,
                                    follow(follower, LZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.23)),
                                    parallel(
                                            intakeForTime(1500),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case Park:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_Park())
                                    //spoolOff
                            );
                        case SwitchSide:
                            return sequential(
                                    follow(follower, SwitchSides()),
                                    instant(() -> swapLaunchingPoses()),
                                    instant(() -> decideIntakeOrLaunchAfterSideSwitch(
                                            CycleState.Cycle3
                                    ))
                            );
                    }
                    break;
                case Cycle3:
                    switch (autoSegment) {
                        case LeavePark:
                            return sequential(
                                    instant(() -> debugStep = "SPOOLING"),
                                    //spoolUp,


                                    instant(() -> debugStep = "FOLLOWING FIRST PATH"),
                                    follow(follower, StartingPose_LaunchingPose()),


                                    instant(() -> {
                                        debugStep = "FIRST PATH COMPLETE";
                                        changeSegment(AutoSegment.CheckHive);
                                    })
                            );
                        case CheckHive:
                            return sequential(
                                    instant(() -> debugStep = "CHECKING HIVE"),
                                    //waitMs(100),
                                    instant(this::checkHiveBeforeLaunch)
                            );
                        case Launch:
                            return sequential(
                                    centerTurret,
                                    flowerIntakeUp,
                                    startThroughput,
                                    waitMs(launchTime),
                                    stopThroughput,
                                    instant(() -> intakeState = IntakeState.NoElements),
                                    //waitMs(waitTillAtag),
                                    instant(() -> decideNextIntake())
                            );

                        case IntakeHP:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_HPIntake1()),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(0.23)),
                                    parallel(
                                            intakeForTime(1500),
                                            follow(follower, NLZLaunchingPose_HPIntake2())
                                    ),
                                    instant(() -> Constants.foresightConfig.maxPathSpeed.set(1.0)),
                                    follow(follower, HPIntake_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffHPIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );
                        case IntakeNLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_NLZFlower()),
                                    setIntakeFlower,
                                    follow(follower, NLZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffNLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );


                        case IntakeLZFlower:
                            return sequential(
                                    flowerIntakeDown,
                                    follow(follower, NLZLaunchingPose_LZFlower()),
                                    setIntakeFlower,
                                    follow(follower, LZFlower_NLZLaunchingPose()),
                                    intakeOff,
                                    MarkOffLZFlowerIntake,
                                    instant(() -> intakeState = IntakeState.ElementsContained),
                                    instant(this::onIntakeFinished)
                            );


                        case SwitchSide:
                            return sequential(
                                    follow(follower, SwitchSides()),
                                    instant(() -> swapLaunchingPoses()),
                                    instant(() -> decideIntakeOrLaunchAfterSideSwitch(
                                            CycleState.Cycle2
                                    ))
                            );


                        case Park:
                            return sequential(
                                    follow(follower, NLZLaunchingPose_Park())
                                    //spoolOff
                            );


                    }
                    break;
            }


        }
        telemetry.addLine("Alliance not set");
        return null;


    }




    // Init: Runs the init sequence.
    @Override
    public void init() {


        Scheduler.reset();


        follower = Constants.create(hardwareMap);


        intake.init(hardwareMap);
        launcher.init(hardwareMap);
        // Webcam is initialized only if Enable ATAG is selected.
        turretControl.init(hardwareMap);
        brannonQuickLauncher.init(hardwareMap);


        // Log completed initialization to Panels and driver station (custom log function)
        log("Status", "Initialized");

        telemetry.update(); // Update driver station after logging


    }




    private void buildPaths() {
        // build paths
    }




    // Start: Makes sure pedro starts correctly configured.
    @Override
    public void start() {


        if (!runBuild ||
                StartingPose == null ||
                LaunchingPose == null ||
                LaunchingPose2 == null) {


            telemetry.addLine("ERROR: Auto setup incomplete!");
            telemetry.update();
            requestOpModeStop();
            return;
        }


        // Never wait for a camera to start once the match begins.
        if (useATag) {
            lastCameraUsbCheck = 0;
            updateCameraStatus(true);
        }

        follower.setPose(StartingPose);
        // Primary launch: selected during INIT
        OpModeStorage.LaunchingPose = LaunchingPose;


// Secondary TeleOp launch: fixed coordinates
        OpModeStorage.LaunchingPoseSecondary =
                poseFactory.of(37.5, 124,313);


        activeAutoCommand = autoRoutine();


        if (activeAutoCommand != null) {
            schedule(activeAutoCommand);
        }
    }


    // Loop: Updates stuff continuously.
    @Override
    public void loop() {
        follower.update();
        currentPose = follower.pose();
        turretControl.aimAtPoint(follower.pose(), true);

        if (useATag) {
            updateCameraStatus(true);

            if (useATag && cameraReady) {
                try {
                    hiveCapture.HiveUpdate();

                    if (autoSegment == AutoSegment.Launch ||
                            autoSegment == AutoSegment.CheckHive) {

                        HiveDetect.HiveMotion motion = getCurrentHiveMotion();

                        if (motion == HiveDetect.HiveMotion.Falling) {
                            hiveFallingDetected = true;
                        } else if (motion == HiveDetect.HiveMotion.Rising) {
                            hiveFallingDetected = false;
                        }
                    }
                } catch (RuntimeException e) {
                    disableATagForCameraFailure("Vision update failed: " + e.getClass().getSimpleName());
                }
            }
        }

        Scheduler.execute();

        telemetry.addData("Pinpoint Heading",
                Math.toDegrees(follower.pose().heading()));

        if (activeAutoCommand != null &&
                !Scheduler.isScheduled(activeAutoCommand)) {


            activeAutoCommand = null;


            if (nextSegmentRequested) {
                nextSegmentRequested = false;


                activeAutoCommand = autoRoutine();


                if (activeAutoCommand != null) {
                    schedule(activeAutoCommand);
                }
            }
        }


        // add your other methods needed in the loop here
        //telemetryData.addData("X", follower.pose().x());
        //telemetryData.addData("Y", follower.pose().y());
        //telemetryData.addData("Heading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Debug Step", debugStep);
        telemetry.addData("Segment", autoSegment);
        telemetry.addData("Follower Mode", follower.mode());
        telemetry.addData("Following", follower.following());


        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData(
                "Heading",
                Math.toDegrees(follower.pose().heading())
        );


        telemetry.addData(
                "Distance to Launch",
                Math.hypot(
                        follower.pose().x() - LaunchingPose.x(),
                        follower.pose().y() - LaunchingPose.y()
                )
        );


        telemetry.addData("Follower Mode", follower.mode());
        telemetry.addData("Alliance Color", locationSelected);
        telemetry.addData("Current Hive Side", hiveSide);
        telemetry.addData("Target AprilTag", currentHive);
        telemetry.addData("Hive Motion", getCurrentHiveMotion());
        telemetry.addData("Advance Amount", advanceAmount);
        telemetry.addData("Switch After Intake", switchAfterIntake);
        telemetry.addData("Cycle", cycleState);
        telemetry.addData("Target Hive", currentHive);
        telemetry.addData("Current Motion", getCurrentHiveMotion());
        telemetry.addData("Falling Detected", hiveFallingDetected);
        telemetry.addData("Advance Amount", advanceAmount);
        telemetry.addData("Switch After Intake", switchAfterIntake);
        telemetry.addData("Camera", cameraStatus);
        telemetry.addData("ATAG",
                !aTagSelected ? "Not Selected" :
                        useATag ? "Enabled" : "Disabled");
        telemetry.update();
    }




    // Init Loop: Runs the selection in init.


    @Override
    public void init_loop() {
        super.init_loop();
        telemetry.clearAll();


        // RESET ALL SELECTIONS
        if (gamepad1.circle) {
            currentHive = "";
            hiveSide = "";

            aTagSelected = false;
            useATag = true;
            cameraReady = false;
            cameraStatus = "Not selected";
            launchesThisCycle = 0;

            alliance = Alliance.UNKNOWN;
            location = AutoStartLocation.UNKNOWN;
            startpose = StartPose.Unknown;
            launchpose = LaunchPose.Unknown;


            humanPlayerIntake = HumanPlayerIntake.UNKNOWN;
            closeFlowerIntake = CloseFlowerIntake.UNKNOWN;
            farFlowerIntake = FarFlowerIntake.UNKNOWN;
            partnerIntakeState = PartnerIntakeState.UNKNOWN;

            allianceSelected = "";
            locationSelected = "";
            startposeSelected = "";
            launchposeSelected = "";


            humanplayerintakeselected = "";
            closeflowerintakeselected = "";
            farflowerintakeselected = "";
            partnerintakeselected = "";

            StartingPose = null;
            LaunchingPose = null;
            LaunchingPose2 = null;


            runBuild = false;


            telemetry.addLine("AUTO SETUP RESET");
            telemetry.addData("Alliance Color", locationSelected);
            telemetry.addData("Current Hive Side", hiveSide);
            telemetry.addData("Target AprilTag", currentHive);
            telemetry.update();
            return;
        }


        telemetry.addLine("===== AUTO SETUP =====");


        // 1. ALLIANCE / HIVE
        if (alliance == Alliance.UNKNOWN) {
            telemetry.addLine("STEP 1/9: SELECT HIVE");
            telemetry.addLine("DPAD UP: Scoring");
            telemetry.addLine("DPAD DOWN: Audience");

            if (gamepad1.dpad_up) {
                alliance = Alliance.HiveUp;
                allianceSelected = "Scoring";
                hiveSide = "Scoring";

            } else if (gamepad1.dpad_down) {
                alliance = Alliance.HiveDown;
                allianceSelected = "Audience";
                hiveSide = "Audience";
            }
        }


        // 2. Alliance
        else if (location == AutoStartLocation.UNKNOWN) {
            telemetry.addLine("STEP 2/9: SELECT ALLIANCE");
            telemetry.addLine("DPAD LEFT: Red");
            telemetry.addLine("DPAD RIGHT: Blue");

            if (gamepad1.dpad_left) {
                location = AutoStartLocation.Red;
                locationSelected = "Red";

                currentHive = "Red" + hiveSide;

            } else if (gamepad1.dpad_right) {
                location = AutoStartLocation.Blue;
                locationSelected = "Blue";

                currentHive = "Blue" + hiveSide;
            }
        }


        // 3. STARTING POSE
        else if (startpose == StartPose.Unknown) {
            telemetry.addLine("STEP 3/9: SELECT STARTING POSE");
            telemetry.addLine("DPAD UP: Primary");
            telemetry.addLine("DPAD DOWN: Secondary");


            if (gamepad1.dpad_up) {
                startpose = StartPose.Primary;
                startposeSelected = "Primary";


                StartingPose = (alliance == Alliance.HiveUp)
                        ? NLZstartPosePrimary
                        : LZstartPosePrimary;


            } else if (gamepad1.dpad_down) {
                startpose = StartPose.Secondary;
                startposeSelected = "Secondary";


                StartingPose = (alliance == Alliance.HiveUp)
                        ? NLZstartPoseSecondary
                        : LZstartPoseSecondary;
            }
        }


        // 4. LAUNCHING POSE
        else if (launchpose == LaunchPose.Unknown) {
            telemetry.addLine("STEP 4/9: SELECT LAUNCHING POSE");
            telemetry.addLine("DPAD LEFT: Primary");
            telemetry.addLine("DPAD RIGHT: Secondary");


            if (gamepad1.dpad_left) {
                launchpose = LaunchPose.Primary;
                launchposeSelected = "Primary";


                if (alliance == Alliance.HiveUp) {
                    LaunchingPose = NLZLaunchPosePrimary;
                    LaunchingPose2 = LZLaunchPosePrimary;
                } else {
                    LaunchingPose = LZLaunchPosePrimary;
                    LaunchingPose2 = NLZLaunchPosePrimary;
                }


            } else if (gamepad1.dpad_right) {
                launchpose = LaunchPose.Secondary;
                launchposeSelected = "Secondary";


                if (alliance == Alliance.HiveUp) {
                    LaunchingPose = NLZLaunchPoseSecondary;
                    LaunchingPose2 = LZLaunchPoseSecondary;
                } else {
                    LaunchingPose = LZLaunchPoseSecondary;
                    LaunchingPose2 = NLZLaunchPoseSecondary;
                }
            }
        }


        // 5. HUMAN PLAYER INTAKE
        else if (humanPlayerIntake == HumanPlayerIntake.UNKNOWN) {
            telemetry.addLine("STEP 5/9: HUMAN PLAYER INTAKE");
            telemetry.addLine("DPAD UP: Use / Open");
            telemetry.addLine("DPAD DOWN: Skip / Closed");


            if (gamepad1.dpad_up) {
                humanPlayerIntake = HumanPlayerIntake.UNUSED;
                humanplayerintakeselected = "Open";
            } else if (gamepad1.dpad_down) {
                humanPlayerIntake = HumanPlayerIntake.USED;
                humanplayerintakeselected = "Closed";
            }
        }


        // 6. CLOSE FLOWER INTAKE
        else if (closeFlowerIntake == CloseFlowerIntake.UNKNOWN) {
            telemetry.addLine("STEP 6/9: CLOSE FLOWER INTAKE");
            telemetry.addLine("DPAD LEFT: Use / Open");
            telemetry.addLine("DPAD RIGHT: Skip / Closed");


            if (gamepad1.dpad_left) {
                closeFlowerIntake = CloseFlowerIntake.UNUSED;
                closeflowerintakeselected = "Open";
            } else if (gamepad1.dpad_right) {
                closeFlowerIntake = CloseFlowerIntake.USED;
                closeflowerintakeselected = "Closed";
            }
        }


        // 7. FAR FLOWER INTAKE
        else if (farFlowerIntake == FarFlowerIntake.UNKNOWN) {
            telemetry.addLine("STEP 7/9: FAR FLOWER INTAKE");
            telemetry.addLine("DPAD UP: Use / Open");
            telemetry.addLine("DPAD DOWN: Skip / Closed");


            if (gamepad1.dpad_up) {
                farFlowerIntake = FarFlowerIntake.UNUSED;
                farflowerintakeselected = "Open";
            } else if (gamepad1.dpad_down) {
                farFlowerIntake = FarFlowerIntake.USED;
                farflowerintakeselected = "Closed";
            }
        }

        // OPTIONAL PARTNER INTAKE SELECTION
        else if (partnerIntakeAllowed()
                && partnerIntakeState == PartnerIntakeState.UNKNOWN) {

            telemetry.addLine("STEP 8/9: PARTNER INTAKE");
            telemetry.addLine("DPAD LEFT: Use partner intake");
            telemetry.addLine("DPAD RIGHT: Skip partner intake");

            if (gamepad1.dpad_left) {
                partnerIntakeState = PartnerIntakeState.UNUSED;
                partnerintakeselected = "Open";
            } else if (gamepad1.dpad_right) {
                partnerIntakeState = PartnerIntakeState.USED;
                partnerintakeselected = "Closed";
            }
        }

        // 8. APRILTAG SELECTION
        else if (!aTagSelected) {

            telemetry.addLine("STEP 9/9: APRILTAG MODE");
            telemetry.addLine("TRIANGLE: Enable ATAG");
            telemetry.addLine("CROSS: Disable ATAG");

            if (gamepad1.triangleWasPressed()) {
                useATag = true;
                aTagSelected = true;
                initOptionalCamera();

            } else if (gamepad1.crossWasPressed()) {
                useATag = false;
                aTagSelected = true;
                cameraReady = false;
                cameraStatus = "Disabled by driver";
            }
        }


        // ALL SELECTIONS COMPLETE
        else {
            if (useATag) {
                updateCameraStatus(false);
            }

            if (!runBuild) {
                buildPaths();
                follower.setPose(StartingPose);
                runBuild = true;
            }


            telemetry.addLine("");
            telemetry.addLine("===== READY FOR PLAY =====");


            telemetry.addData("Start X", StartingPose.x());
            telemetry.addData("Start Y", StartingPose.y());
            telemetry.addData(
                    "Start Heading",
                    Math.toDegrees(StartingPose.heading())
            );


            telemetry.addData("Launch X", LaunchingPose.x());
            telemetry.addData("Launch Y", LaunchingPose.y());
            telemetry.addData(
                    "Launch Heading",
                    Math.toDegrees(LaunchingPose.heading())
            );
        }


        // ALWAYS DISPLAY CURRENT SELECTIONS
        telemetry.addLine("");
        telemetry.addLine("===== CURRENT SELECTIONS =====");


        telemetry.addData("Hive", allianceSelected.isEmpty()
                ? "Not selected" : allianceSelected);


        telemetry.addData("Start Location", locationSelected.isEmpty()
                ? "Not selected" : locationSelected);


        telemetry.addData("Starting Pose", startposeSelected.isEmpty()
                ? "Not selected" : startposeSelected);


        telemetry.addData("Launching Pose", launchposeSelected.isEmpty()
                ? "Not selected" : launchposeSelected);


        telemetry.addData("HP Intake", humanplayerintakeselected.isEmpty()
                ? "Not selected" : humanplayerintakeselected);


        telemetry.addData("Close Flower", closeflowerintakeselected.isEmpty()
                ? "Not selected" : closeflowerintakeselected);


        telemetry.addData("Far Flower", farflowerintakeselected.isEmpty()
                ? "Not selected" : farflowerintakeselected);

        telemetry.addData("Partner Intake", !partnerIntakeAllowed()
                ? "Not Applicable" : partnerintakeselected.isEmpty()
                                     ? "Not selected" : partnerintakeselected);




        telemetry.addLine("");
        telemetry.addLine("CIRCLE: Reset all selections");

        telemetry.addData("Alliance Color", locationSelected);
        telemetry.addData("Hive Side", hiveSide);
        telemetry.addData("Target AprilTag", currentHive);
        telemetry.addData("Camera", cameraStatus);
        telemetry.addData("ATAG", !aTagSelected ? "Not Selected" :
                useATag ? "Enabled" : "Disabled");


        telemetry.update();
    }








    // State machine handling the yeeting of elements in autonomous
    // Assumes yeet position is always the same throughout autonomous




    //public void setPathState(int pState) {
    //pathState = pState;
    //}




    // Custom logging function to support telemetry and Panels




    private void log(String caption, Object... text) {


        if (text.length == 1) {
            telemetry.addData(caption, text[0]);
            //panelsTelemetry.debug(caption + ": " + text[0]);


        } else if (text.length >= 2) {
            StringBuilder message = new StringBuilder();


            for (int i = 0; i < text.length; i++) {
                message.append(text[i]);


                if (i < text.length - 1) {
                    message.append(" ");
                }
            }
            telemetry.addData(caption, message.toString());
            //panelsTelemetry.debug(caption + ": " + message);
        }
    }
    @Override
    public void stop() {
        // Save only where the robot actually ended
        OpModeStorage.Park = follower.pose();
    }
}
