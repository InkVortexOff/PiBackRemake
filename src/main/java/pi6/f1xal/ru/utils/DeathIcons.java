package pi6.f1xal.ru.utils;

import org.bukkit.Material;

 
                                                                
  
                        
                                                              
 
public final class DeathIcons {

    private DeathIcons() {
    }

    
    private static final String[][] RULES = {
            
            {
                    "MAGMA_BLOCK",
                    "Огонь/лава",
                    "лава",
                    "огн",
                    "сгор",
                    "горел",
                    "горяч",
                    "пламя",
                    "растаял",
                    "огненным шаром"
            },

            
            {
                    "BLUE_STAINED_GLASS_PANE",
                    "Утопление",
                    "утонул"
            },

            
            {
                    "BLACK_STAINED_GLASS_PANE",
                    "Пустота",
                    "пустот"
            },

            
            {
                    "CYAN_STAINED_GLASS_PANE",
                    "Падение/столкновение",
                    "высот",
                    "упал",
                    "врезал",
                    "разбился",
                    "столкн"
            },

            
            {
                    "TNT",
                    "Взрыв",
                    "взорв",
                    "взрыв",
                    "динамит",
                    "кристал"
            },

            
            {
                    "LIGHT_BLUE_STAINED_GLASS_PANE",
                    "Молния",
                    "молн"
            },

            
            {
                    "PLAYER_HEAD",
                    "Игрок",
                    "игроком"
            },

            
            {
                    "MAGENTA_STAINED_GLASS_PANE",
                    "Магия/эффекты",
                    "иссушен",
                    "отравл",
                    "шип",
                    "маги",
                    "дыхание",
                    "эффект",
                    "зелье"
            },

            
            {
                    "DRAGON_HEAD",
                    "Дракон",
                    "дракон"
            },

            
            {
                    "GREEN_STAINED_GLASS_PANE",
                    "Моб",
                    "мобом",
                    "зомби",
                    "скелет",
                    "крипер",
                    "паук",
                    "эндерм",
                    "ведьм",
                    "варден",
                    "голем",
                    "пчел",
                    "волк",
                    "разбойник",
                    "ифрит",
                    "гаст",
                    "слиз",
                    "магм",
                    "фантом",
                    "утопленник",
                    "кадавр",
                    "зимогор",
                    "шалкер",
                    "страж",
                    "пиглин",
                    "хоглин",
                    "векс",
                    "иссушитель",
                    "житель",
                    "поборник",
                    "заклинатель",
                    "разоритель",
                    "визер-скелет",
                    "магмовый куб",
                    "пещерный паук",
                    "древний страж",
                    "зоглин",
                    "пиглин-громила",
                    "белый медведь",
                    "козёл",
                    "зомби-житель",
                    "звуковой"
            },

            
            {
                    "ROTTEN_FLESH",
                    "Голод",
                    "голод"
            },

            
            {
                    "LIGHT_GRAY_STAINED_GLASS_PANE",
                    "Снаряд",
                    "застрелен",
                    "стрел",
                    "снаряд"
            },

            
            {
                    "ANVIL",
                    "Падающий блок",
                    "раздавлен",
                    "падающий блок",
                    "наковальн"
            },

            
            {
                    "CACTUS",
                    "Контакт/растения",
                    "контакт",
                    "кактус",
                    "сладк",
                    "ягод"
            },

            
            {
                    "BLUE_ICE",
                    "Заморозка",
                    "замёрз",
                    "замерз"
            },

            
            {
                    "GRAY_STAINED_GLASS_PANE",
                    "Удушение/давка/прочее",
                    "задох",
                    "задавл",
                    "самоубийств",
                    "высох"
            }
    };

     
                                       
     
    public static Material icon(String reason) {
        String r = reason == null ? "" : reason.toLowerCase();

        for (String[] rule : RULES) {
            for (int i = 2; i < rule.length; i++) {
                String keyword = rule[i].trim().toLowerCase();

                if (!keyword.isEmpty() && r.contains(keyword)) {
                    Material material = Material.matchMaterial(rule[0].trim());
                    return material == null ? Material.WRITABLE_BOOK : material;
                }
            }
        }

        return Material.WRITABLE_BOOK;
    }

     
                                                 
     
    public static String category(String reason) {
        String r = reason == null ? "" : reason.toLowerCase();

        for (String[] rule : RULES) {
            for (int i = 2; i < rule.length; i++) {
                String keyword = rule[i].trim().toLowerCase();

                if (!keyword.isEmpty() && r.contains(keyword)) {
                    return rule[1].trim();
                }
            }
        }

        return "Другое";
    }
}