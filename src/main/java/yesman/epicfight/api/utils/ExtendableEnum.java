package yesman.epicfight.api.utils;

public interface ExtendableEnum {
	int universalOrdinal();

	/// Gives the name to another enum that uses the same one, [Object#toString] has to return a new name then.
	/// Returns false when the name can't change
	default boolean yieldName() {
		return false;
	}
}