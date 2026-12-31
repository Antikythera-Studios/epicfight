package yesman.epicfight.skill;

public enum SkillSlots implements SkillSlot {
	COMBO_ATTACKS(SkillCategories.BASIC_ATTACK),
	DODGE(SkillCategories.DODGE),
	PASSIVE1(SkillCategories.PASSIVE),
	PASSIVE2(SkillCategories.PASSIVE),
	PASSIVE3(SkillCategories.PASSIVE),
	PASSIVE4(SkillCategories.PASSIVE),
	PASSIVE5(SkillCategories.PASSIVE),
	PASSIVE6(SkillCategories.PASSIVE),
	PASSIVE7(SkillCategories.PASSIVE),
	PASSIVE8(SkillCategories.PASSIVE),
	PASSIVE9(SkillCategories.PASSIVE),
	PASSIVE10(SkillCategories.PASSIVE),
	PASSIVE11(SkillCategories.PASSIVE),
	PASSIVE12(SkillCategories.PASSIVE),
	PASSIVE13(SkillCategories.PASSIVE),
	PASSIVE14(SkillCategories.PASSIVE),
	PASSIVE15(SkillCategories.PASSIVE),
	PASSIVE16(SkillCategories.PASSIVE),
	WEAPON_PASSIVE(SkillCategories.WEAPON_PASSIVE),
	WEAPON_INNATE(SkillCategories.WEAPON_INNATE),
	GUARD(SkillCategories.GUARD),
	KNOCKDOWN_WAKEUP(SkillCategories.KNOCKDOWN_WAKEUP),
	MOVER(SkillCategories.MOVER),
	IDENTITY(SkillCategories.IDENTITY),
	;

	/// The maximum number of passive slots this mod statically declares. Used as the
	/// upper bound for the [yesman.epicfight.world.gamerule.EpicFightGameRules#MAX_PASSIVE_SKILLS]
	/// game rule so the rule never asks for more slots than actually exist.
	public static final int CORE_PASSIVE_SLOT_COUNT = 16;
	
	SkillCategory category;
	int id;
	private boolean nameTaken;
	
	SkillSlots(SkillCategory category) {
		this.category = category;
		this.id = SkillSlot.ENUM_MANAGER.assign(this);
	}
	
	@Override
	public SkillCategory category() {
		return this.category;
	}
	
	@Override
	public int universalOrdinal() {
		return this.id;
	}

	/// The slots from PASSIVE4 on give their name to addons that already had slots called like that
	@Override
	public boolean yieldName() {
		if (this.category != SkillCategories.PASSIVE || this.ordinal() <= 4) {
			return false;
		}

		this.nameTaken = true;
		return true;
	}

	@Override
	public String toString() {
		return this.nameTaken ? "CORE_" + this.name() : this.name();
	}
}