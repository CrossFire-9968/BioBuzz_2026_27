
package org.firstinspires.ftc.teamcode;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;

public class OpModeStorage {

    private static final PoseFactory poseFactory =
            PoseFactory.degrees();

    // Primary launching position
    public static Pose LaunchingPose =
            poseFactory.of(50, 8.5, 270);

    // Secondary launching position
    public static Pose LaunchingPoseSecondary =
            poseFactory.of(50, 124,90);

    // Where autonomous ended
    public static Pose Park =
            poseFactory.of(16, 92.926,180);
}
