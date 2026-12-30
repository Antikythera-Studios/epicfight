package yesman.epicfight.api.collider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.phys.AABB;


public class MultiOBBCollider extends MultiCollider<OBBCollider> {
	public MultiOBBCollider(int arrayLength, double vertexX, double vertexY, double vertexZ, double centerX, double centerY, double centerZ) {
		super(arrayLength, centerX, centerY, centerZ, null);
		
		AABB aabb = OBBCollider.getInitialAABB(vertexX, vertexY, vertexZ, centerX, centerY, centerZ);
		OBBCollider colliderForAll = new OBBCollider(aabb, vertexX, vertexY, vertexZ, centerX, centerY, centerZ);
		
		for (int i = 0; i < arrayLength; i++) {
			this.colliders.add(colliderForAll);
		}
	}
	
	public MultiOBBCollider(OBBCollider... colliders) {
		super(colliders);
	}
	
    @Override
    public MultiOBBCollider deepCopy() {
        return new MultiOBBCollider(this.colliders.stream().map(OBBCollider::deepCopy).toArray(OBBCollider[]::new));
    }

	@Override
	public CompoundTag serialize(CompoundTag resultTag) {
		if (resultTag == null) {
			resultTag = new CompoundTag();
		}
		
		resultTag.putInt("number", this.numberOfColliders);
		
		ListTag center = new ListTag();
		
		center.add(DoubleTag.valueOf(this.modelCenter.x));
		center.add(DoubleTag.valueOf(this.modelCenter.y));
		center.add(DoubleTag.valueOf(this.modelCenter.z));
		
		resultTag.put("center", center);
		
		ListTag size = new ListTag();
		
		size.add(DoubleTag.valueOf(this.colliders.get(0).modelVertices[1].x));
		size.add(DoubleTag.valueOf(this.colliders.get(0).modelVertices[1].y));
		size.add(DoubleTag.valueOf(this.colliders.get(0).modelVertices[1].z));
		
		resultTag.put("size", size);
		
		return resultTag;
	}
}
