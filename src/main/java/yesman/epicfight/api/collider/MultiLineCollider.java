package yesman.epicfight.api.collider;

public class MultiLineCollider extends MultiCollider<LineCollider> {
    public MultiLineCollider(int count, double x, double y, double z, double dx, double dy, double dz) {
        super(count, x, y, z, LineCollider.getInitialAABB(x, y, z, dx, dy, dz));
        LineCollider line = new LineCollider(x, y, z, dx, dy, dz);
        for (int i = 0; i < count; i++) {
            this.colliders.add(line);
        }
    }

    @Override
    public MultiLineCollider deepCopy() {
        LineCollider line = this.colliders.getFirst();
        return new MultiLineCollider(this.numberOfColliders,
            line.modelCenter.x, line.modelCenter.y, line.modelCenter.z,
            line.modelVec.x, line.modelVec.y, line.modelVec.z);
    }
}
