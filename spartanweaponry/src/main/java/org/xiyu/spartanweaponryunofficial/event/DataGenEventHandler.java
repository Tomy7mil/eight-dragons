package org.xiyu.spartanweaponryunofficial.event;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.data.*;

@EventBusSubscriber(modid = ModSpartanWeaponry.ID)
public class DataGenEventHandler {
    @SubscribeEvent
    public static void onDataGatherClient(GatherDataEvent.Client ev) {
        ev.addProvider(ModBlockModelProvider::new);
        ev.addProvider(ModSoundDefinitionsProvider::new);
    }

    /**
     * 26.4: datapack registry contents (damage types, loot tables, advancements, recipes) are bootstrapped here and
     * generated automatically; they are also visible to the tag providers through {@link GatherDataEvent#registries()}.
     */
    @SubscribeEvent
    public static void onGatherRegistryEntries(GatherDataRegistryEntriesEvent ev) {
        ModDatapackRegistriesProvider.gather(ev);
        ev.add(net.minecraft.core.registries.Registries.LOOT_TABLE, new ModLootTablesProvider());
        ev.add(net.minecraft.core.registries.Registries.ADVANCEMENT, new ModAdvancementProvider());
        ev.recipe(ModRecipeProvider::new);
    }

    @SuppressWarnings("deprecation")
    @SubscribeEvent
    public static void onDataGatherServer(GatherDataEvent.Server ev) {
/*		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		
		// Find files to convert
		File langDir = new File("../src/main/resources/assets/spartan_weaponry_unofficial/lang");
		if(!langDir.exists())
			throw new IllegalArgumentException("Cannot find lang directory!");

		// Exclude the english language file and any file that isn't a Json file
		String[] langList = langDir.list((file, name) -> name.endsWith(".json") && !name.contains("en_us.json"));
		Log.info("Found " + langList.length +  " lang files: " + String.join(", ", langList));
		
		// Load the conversion names file
		File conversionFile = new File("conversion_names.json");
		if(!conversionFile.exists())
			throw new IllegalArgumentException("Cannot find" + conversionFile.getName() + "!");
		
		Map<String, String> conversions = null;
		try 
		{
			Reader conversionreader = Files.newBufferedReader(conversionFile.toPath(), StandardCharsets.UTF_8);
			JsonObject json = JsonParser.parseReader(conversionreader).getAsJsonObject();
			conversions = json.asMap().entrySet().stream().collect(Collectors.toUnmodifiableMap((value) -> value.getKey(), (value) -> value.getValue().getAsString()));
		} catch (Exception e) 
		{
			e.printStackTrace();
		}
		
		if(conversions == null)
			throw new IllegalStateException("Couldn't load " + conversionFile.getName() + "!");
		
		File convertedLangDir = new File("lang");
		if(!convertedLangDir.exists())
			convertedLangDir.mkdirs();
		
		// Convert every language file except for the english one
		for(String fileName : langList)
		{
			File inputFile = new File(langDir, fileName);
			if(!inputFile.exists())
			{
				Log.warn("Skipped missing file: " + inputFile + "!");
				continue;
			}
			
			File outputFile = new File(convertedLangDir, fileName);
			try
			{
				Reader inputReader = Files.newBufferedReader(inputFile.toPath(), StandardCharsets.UTF_8);
				JsonObject json = JsonParser.parseReader(inputReader).getAsJsonObject();
				JsonObject newJson = new JsonObject();
				int replaced = 0;
				// Perform the conversion here
				for(String key : json.keySet())
				{
					String value = json.get(key).getAsString();
					
					if(conversions.containsKey(key))
					{
						newJson.addProperty(conversions.get(key), value);
						replaced++;
					}
					else
						newJson.addProperty(key, value);
				}
				
				JsonWriter jsonWriter = gson.newJsonWriter(new FileWriter(outputFile));
				jsonWriter.setIndent("    ");
				gson.toJson(newJson, jsonWriter);
				jsonWriter.close();
				Log.info("Replaced " + replaced + " values in file " + fileName + "!");
				
			} catch (Exception e)
			{
				e.printStackTrace();
			}
			
		}
		Log.info("Finished converting language JSON files!");*/

        // Damage types, loot tables, advancements and recipes: see onGatherRegistryEntries.
        // ModItemModelProvider currently doesn't implement DataProvider in the 26.1 migration branch.
        ev.addProvider(ModBlockTagsProvider::new);
        ev.addProvider(ModItemTagsProvider::new);
        ev.addProvider(ModEntityTypeTagsProvider::new);
        ev.addProvider(ModDamageTypeTagsProvider::new);
        ev.addProvider(ModWeaponTraitTagsProvider::new);
//		gen.addProvider(true, new ModGlobalLootModifierProvider(gen));
    }
}
