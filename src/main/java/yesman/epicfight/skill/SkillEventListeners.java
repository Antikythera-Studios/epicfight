package yesman.epicfight.skill;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.modscan.ModAnnotation;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.jetbrains.annotations.ApiStatus;
import yesman.epicfight.EpicFight;

import java.lang.annotation.ElementType;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/// Listeners of the [SkillEvent] kind, which addons made for older versions have in their skills.
@ApiStatus.Internal
@SuppressWarnings("deprecation")
public final class SkillEventListeners {
	/// Annotated methods by the name of their class. Read from the scan of the mod loader, as listing the methods
	/// of a skill class crashes dedicated servers when one of them uses a client class.
	private static Map<String, List<ModFileScanData.AnnotationData>> annotatedMethods;
	
	record Listener(String caller, Class<?> event, SkillEvent.Side side, int priority, BiConsumer<Event, SkillContainer> task) {
		boolean replaces(Listener other) {
			return this.caller.equals(other.caller) && this.event == other.event && this.side == other.side;
		}
	}
	
	private record Call(Listener listener, SkillContainer container) {
	}
	
	/// Calls the matching listeners of all equipped skills, the highest priority first.
	public static <T extends Event> T fire(SkillContainer[] containers, String caller, T event) {
		List<Call> calls = null;
		
		for (SkillContainer container : containers) {
			if (container.getSkill() == null) {
				continue;
			}
			
			for (Listener listener : container.getSkill().eventListeners) {
				if (listener.event == event.getClass() && listener.caller.equals(caller) && listener.side.predicate.test(container.getExecutor())) {
					if (calls == null) {
						calls = new ArrayList<> ();
					}
					
					calls.add(new Call(listener, container));
				}
			}
		}
		
		if (calls != null) {
			calls.sort(Comparator.comparingInt((Call call) -> call.listener.priority).reversed());
			calls.forEach(call -> call.listener.task.accept(event, call.container));
		}
		
		return event;
	}
	
	/// The listeners of a skill: the given ones and its annotated methods, where a class goes before the ones it extends.
	static List<Listener> of(Class<?> skillClass, List<Listener> added) {
		List<Listener> listeners = new ArrayList<> (added);
		
		for (Class<?> declaring = skillClass; declaring != null && declaring != Skill.class; declaring = declaring.getSuperclass()) {
			for (ModFileScanData.AnnotationData data : getAnnotatedMethods().getOrDefault(declaring.getName(), List.of())) {
				if (declaring != skillClass && Boolean.FALSE.equals(data.annotationData().get("extendable"))) {
					continue;
				}
				
				Listener listener = read(skillClass, data);
				
				if (listener != null && listeners.stream().noneMatch(other -> other.replaces(listener))) {
					listeners.add(listener);
				}
			}
		}
		
		return List.copyOf(listeners);
	}
	
	private static Listener read(Class<?> skillClass, ModFileScanData.AnnotationData data) {
		Map<String, Object> values = data.annotationData();
		SkillEvent.Side side = SkillEvent.Side.valueOf(((ModAnnotation.EnumHolder)values.get("side")).value());
		
		if (side == SkillEvent.Side.CLIENT && !FMLEnvironment.dist.isClient()) {
			return null;
		}
		
		int descriptor = data.memberName().indexOf('(');
		String name = data.memberName().substring(0, descriptor);
		
		try {
			MethodType type = MethodType.fromMethodDescriptorString(data.memberName().substring(descriptor), skillClass.getClassLoader());
			
			if (type.parameterCount() != 2 || !Event.class.isAssignableFrom(type.parameterType(0)) || type.parameterType(1) != SkillContainer.class) {
				throw new IllegalArgumentException("The method must have the parameters (event, skillcontainer)");
			}
			
			MethodHandle method = MethodHandles.publicLookup().findVirtual(skillClass, name, type).asType(MethodType.methodType(void.class, Skill.class, Event.class, SkillContainer.class));
			
			return new Listener((String)values.getOrDefault("caller", EpicFight.MODID), type.parameterType(0), side, (int)values.getOrDefault("priority", -1), (event, container) -> {
				try {
					method.invokeExact(container.getSkill(), event, container);
				} catch (Throwable e) {
					EpicFight.LOGGER.error("Failed to call the event {} of the skill {}", name, container.getSkill(), e);
				}
			});
		} catch (ReflectiveOperationException | IllegalArgumentException | TypeNotPresentException e) {
			EpicFight.LOGGER.error("Failed to read the event {} of the skill class {}", name, skillClass.getName(), e);
			return null;
		}
	}
	
	private static synchronized Map<String, List<ModFileScanData.AnnotationData>> getAnnotatedMethods() {
		if (annotatedMethods == null) {
			annotatedMethods = ModList.get().getAllScanData().stream()
				.flatMap(scanData -> scanData.getAnnotatedBy(SkillEvent.class, ElementType.METHOD))
				.collect(Collectors.groupingBy(data -> data.clazz().getClassName()));
		}
		
		return annotatedMethods;
	}
	
	private SkillEventListeners() {}
}
