package dev.bassiens.cosmetics.physics;

/**
 * Angular spring-damper around a rest pose (pitch, yaw, roll in radians), integrated with
 * semi-implicit Euler at a fixed step. Keeps the previous tick's state so rendering can interpolate.
 */
public final class JiggleBone {
	private static final float FIXED_DT = 1.0f / 60.0f;
	private static final int STEPS_PER_TICK = 3; // one client tick is 0.05 s
	private static final float MAX_VELOCITY = 20.0f;

	private final float stiffness;
	private final float damping;
	private final float limit;
	private final float[] angle = new float[3];
	private final float[] previous = new float[3];
	private final float[] velocity = new float[3];

	public JiggleBone(float stiffness, float damping, float limitDegrees) {
		this.stiffness = stiffness;
		this.damping = damping;
		this.limit = (float) Math.toRadians(limitDegrees);
	}

	/** Advances one client tick under a constant external angular acceleration. */
	public void tick(float forcePitch, float forceYaw, float forceRoll) {
		float[] force = {forcePitch, forceYaw, forceRoll};
		System.arraycopy(angle, 0, previous, 0, 3);
		for (int step = 0; step < STEPS_PER_TICK; step++) {
			for (int axis = 0; axis < 3; axis++) {
				float acceleration = -stiffness * angle[axis] - damping * velocity[axis] + force[axis];
				velocity[axis] = clamp(velocity[axis] + acceleration * FIXED_DT, MAX_VELOCITY);
				angle[axis] += velocity[axis] * FIXED_DT;
				if (Math.abs(angle[axis]) > limit) {
					angle[axis] = clamp(angle[axis], limit);
					velocity[axis] = 0;
				}
			}
		}
	}

	public void impulse(float pitch, float yaw, float roll) {
		velocity[0] = clamp(velocity[0] + pitch, MAX_VELOCITY);
		velocity[1] = clamp(velocity[1] + yaw, MAX_VELOCITY);
		velocity[2] = clamp(velocity[2] + roll, MAX_VELOCITY);
	}

	public void reset() {
		for (int axis = 0; axis < 3; axis++) {
			angle[axis] = previous[axis] = velocity[axis] = 0;
		}
	}

	public float pitch(float partialTick) {
		return lerp(0, partialTick);
	}

	public float yaw(float partialTick) {
		return lerp(1, partialTick);
	}

	public float roll(float partialTick) {
		return lerp(2, partialTick);
	}

	private float lerp(int axis, float t) {
		return previous[axis] + (angle[axis] - previous[axis]) * t;
	}

	private static float clamp(float value, float max) {
		return Math.max(-max, Math.min(max, value));
	}
}
