package yesman.epicfight.api.client.model.rebake;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;

import yesman.epicfight.api.utils.math.OpenMatrix4f;

/// Moves the loose pieces of a rebaked model, like a cape, the way their own renderer moves them.
public final class LiveMotion {
	private static final float SAME_LENGTH = 1.0F / 512.0F;

	private static final float MOVED = 1.0F / 2048.0F;

	private final RawMesh baked;
	private final List<Piece> pieces = Lists.newArrayList();

	private LiveMotion(RawMesh baked) {
		this.baked = baked;
	}

	private static final class Piece {
		private final int[] corners;
		private final Matrix4f fromBaked;

		@Nullable
		private OpenMatrix4f motion;

		private Piece(int[] corners, Matrix4f fromBaked) {
			this.corners = corners;
			this.fromBaked = fromBaked;
		}
	}

	/// Lets each group of the mesh follow the piece of the recorded draw that it came from.
	@Nullable
	static LiveMotion attach(RawMesh mesh, RawMesh baked) {
		Map<List<Float>, Integer> vertices = Maps.newHashMap();

		for (int v = 0; v < baked.vertexCount(); v++) {
			vertices.putIfAbsent(keyOf(baked, v), v);
		}

		LiveMotion live = new LiveMotion(baked);

		for (RawMesh.Group group : mesh.groups()) {
			if (group.liveTransform != null || group.isEmpty()) {
				continue;
			}

			int[] corners = cornersOf(mesh, group, vertices);
			Matrix4f frame = corners == null ? null : frameOf(baked, corners);

			if (frame != null) {
				Piece piece = new Piece(corners, frame.invertAffine());
				live.pieces.add(piece);
				group.liveTransform = () -> piece.motion;
			}
		}

		return live.pieces.isEmpty() ? null : live;
	}

	/// Moves the pieces to where they are in the given draw, and returns whether any of them had to move.
	boolean follow(RawMesh drawn) {
		boolean usable = drawn.vertexCount() == this.baked.vertexCount();
		boolean moved = false;

		for (Piece piece : this.pieces) {
			piece.motion = null;

			if (!usable || !hasMoved(this.baked, drawn, piece.corners) || !keepsShape(this.baked, drawn, piece.corners)) {
				continue;
			}

			Matrix4f frame = frameOf(drawn, piece.corners);

			if (frame != null) {
				piece.motion = OpenMatrix4f.importFromMojangMatrix(frame.mul(piece.fromBaked));
				moved = true;
			}
		}

		return moved;
	}

	private static List<Float> keyOf(RawMesh mesh, int v) {
		return List.of(mesh.px(v), mesh.py(v), mesh.pz(v), mesh.u(v), mesh.v(v));
	}

	/// Finds the recorded vertices of the widest triangle in the group.
	@Nullable
	private static int[] cornersOf(RawMesh mesh, RawMesh.Group group, Map<List<Float>, Integer> vertices) {
		int[] widest = null;
		float most = 0.0F;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			int[] own = { mesh.triangleVertex(t, 0), mesh.triangleVertex(t, 1), mesh.triangleVertex(t, 2) };
			float area = edge(mesh, own[0], own[1]).cross(edge(mesh, own[0], own[2])).length();

			if (area <= most) {
				continue;
			}

			Integer a = vertices.get(keyOf(mesh, own[0])), b = vertices.get(keyOf(mesh, own[1])), c = vertices.get(keyOf(mesh, own[2]));

			if (a != null && b != null && c != null) {
				widest = new int[] { a, b, c };
				most = area;
			}
		}

		return widest;
	}

	private static Vector3f edge(RawMesh mesh, int from, int to) {
		return new Vector3f(mesh.px(to) - mesh.px(from), mesh.py(to) - mesh.py(from), mesh.pz(to) - mesh.pz(from));
	}

	@Nullable
	private static Matrix4f frameOf(RawMesh mesh, int[] corners) {
		Vector3f x = edge(mesh, corners[0], corners[1]);
		Vector3f z = new Vector3f(x).cross(edge(mesh, corners[0], corners[2]));

		if (x.length() < 1.0E-5F || z.length() < 1.0E-8F) {
			return null;
		}

		x.normalize();
		z.normalize();
		Vector3f y = new Vector3f(z).cross(x);

		return new Matrix4f(x.x, x.y, x.z, 0.0F, y.x, y.y, y.z, 0.0F, z.x, z.y, z.z, 0.0F,
			mesh.px(corners[0]), mesh.py(corners[0]), mesh.pz(corners[0]), 1.0F);
	}

	private static boolean hasMoved(RawMesh from, RawMesh to, int[] corners) {
		for (int v : corners) {
			if (Math.abs(from.px(v) - to.px(v)) > MOVED || Math.abs(from.py(v) - to.py(v)) > MOVED || Math.abs(from.pz(v) - to.pz(v)) > MOVED) {
				return true;
			}
		}

		return false;
	}

	private static boolean keepsShape(RawMesh from, RawMesh to, int[] corners) {
		for (int i = 0; i < 3; i++) {
			int a = corners[i], b = corners[(i + 1) % 3];

			if (Math.abs(edge(from, a, b).length() - edge(to, a, b).length()) > SAME_LENGTH) {
				return false;
			}
		}

		return true;
	}
}
