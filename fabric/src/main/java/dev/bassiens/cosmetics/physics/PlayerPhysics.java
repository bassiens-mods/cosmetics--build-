package dev.bassiens.cosmetics.physics;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Feeds the local player's movement into the cosmetic bones once per client tick. */
public final class PlayerPhysics {
	public static final int TAIL_SEGMENTS = 4;
	private static final double TELEPORT_DISTANCE = 4.0;
	private static final float MAX_ACCELERATION = 40.0f;

	public final JiggleBone leftEar = new JiggleBone(60, 8.5f, 30);
	public final JiggleBone rightEar = new JiggleBone(55, 8.0f, 30);
	public final JiggleBone hat = new JiggleBone(80, 9.0f, 12);
	public final JiggleBone halo = new JiggleBone(28, 4.8f, 25);
	public final JiggleBone[] tail = new JiggleBone[TAIL_SEGMENTS];

	private LocalPlayer owner;
	private Vec3 lastPosition;
	private Vec3 lastVelocity = Vec3.ZERO;
	private float lastHeadYaw;
	private float groundSpeed;

	public PlayerPhysics() {
		for (int i = 0; i < TAIL_SEGMENTS; i++) {
			// Softer towards the tip so the motion travels down the tail.
			tail[i] = new JiggleBone(40 - i * 5, 6.0f - i * 0.5f, 32);
		}
	}

	public void tick(LocalPlayer player, float strength) {
		Vec3 position = player.position();
		float headYaw = player.getYHeadRot();
		if (player != owner || position.distanceTo(lastPosition) > TELEPORT_DISTANCE) {
			reset();
			owner = player;
			lastPosition = position;
			lastHeadYaw = headYaw;
			return;
		}

		Vec3 velocity = position.subtract(lastPosition).scale(20); // blocks per second
		Vec3 acceleration = velocity.subtract(lastVelocity).scale(20);
		float turn = Mth.wrapDegrees(headYaw - lastHeadYaw) * Mth.DEG_TO_RAD;
		groundSpeed = (float) Math.hypot(velocity.x, velocity.z);
		lastPosition = position;
		lastVelocity = velocity;
		lastHeadYaw = headYaw;

		float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		float speed = (float) (-velocity.x * sin + velocity.z * cos);
		float forward = clampAcceleration(-acceleration.x * sin + acceleration.z * cos);
		float right = clampAcceleration(-acceleration.x * cos - acceleration.z * sin);
		float up = clampAcceleration(acceleration.y);
		float fall = (float) Math.max(-20, Math.min(20, velocity.y));

		float earPitch = (-forward * 0.6f - speed * 2.0f - Math.abs(up) * 0.4f) * strength;
		float earRoll = (-right * 0.5f - turn * 25) * strength;
		leftEar.tick(earPitch, 0, earRoll);
		rightEar.tick(earPitch, 0, earRoll);
		hat.tick(earPitch * 0.5f, 0, earRoll * 0.5f);
		halo.tick(earPitch * 0.4f - up * 0.3f * strength, 0, earRoll * 0.6f);

		float tailPitch = (speed * 1.5f - fall * 1.6f - up * 0.4f) * strength;
		float tailYaw = (turn * 40 + right * 0.6f) * strength;
		// A slow idle sway keeps the tail alive while standing still.
		float sway = Mth.sin(player.tickCount * 0.12f) * 2.5f * strength;
		for (int i = 0; i < TAIL_SEGMENTS; i++) {
			tail[i].tick(tailPitch, tailYaw + sway, 0);
		}
	}

	/** Horizontal speed in blocks per second, as of the last tick. */
	public float groundSpeed() {
		return groundSpeed;
	}

	/** A kick used by the menu's "Shake" button. */
	public void shake() {
		leftEar.impulse(-5, 0, 4);
		rightEar.impulse(-5, 0, -4);
		hat.impulse(-2, 0, 2);
		halo.impulse(3, 0, 3);
		for (JiggleBone segment : tail) {
			segment.impulse(3, 7, 0);
		}
	}

	public void reset() {
		leftEar.reset();
		rightEar.reset();
		hat.reset();
		halo.reset();
		for (JiggleBone segment : tail) {
			segment.reset();
		}
		lastVelocity = Vec3.ZERO;
		groundSpeed = 0;
		owner = null;
	}

	private static float clampAcceleration(double value) {
		return (float) Math.max(-MAX_ACCELERATION, Math.min(MAX_ACCELERATION, value));
	}
}
