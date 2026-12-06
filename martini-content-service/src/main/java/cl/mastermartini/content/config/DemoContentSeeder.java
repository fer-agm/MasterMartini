package cl.mastermartini.content.config;

import cl.mastermartini.content.model.Post;
import cl.mastermartini.content.model.Recipe;
import cl.mastermartini.content.repository.PostRepository;
import cl.mastermartini.content.repository.RecipeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Contenido de ejemplo cuando las tablas están vacías. Mismo orden que el de la app, de modo que
 * los ids (1 y 2) coinciden con los datos de ejemplo locales. authorId 1 = Chef Demo.
 */
@Component
@ConditionalOnProperty(name = "martini.seed-demo-content", havingValue = "true")
public class DemoContentSeeder implements CommandLineRunner {
    private final RecipeRepository recipes;
    private final PostRepository posts;

    public DemoContentSeeder(RecipeRepository recipes, PostRepository posts) {
        this.recipes = recipes;
        this.posts = posts;
    }

    @Override
    public void run(String... args) {
        long now = System.currentTimeMillis();
        if (recipes.count() == 0) {
            recipes.save(new Recipe("Postre individual con sabor a chocolate, café y avellanas", "Chocolatería",
                    "Master Martini y la chef Rita Busalacchi presentan Coffee Break elaborada con la crema 100% vegetal sin lactosa y chocolate con auténtico sabor a chocolate con leche.",
                    "100gr Agua\n34gr Chocolate Master Martini 22/24 MG\n25gr Azúcar Blanco\n2gr Pectina\n22gr Café Soluble\n110gr Jarabe de glucosa 42DE\n34gr Master Martini Plant Based Dual de avellanas",
                    "Poner todos los ingredientes a derretir a baño maría hasta llegar a ebulalción batiendo ligeramente. Hirviendo nos aseguramos que todos los olores de nuestra preparación se desarrollen y se mezclen, así como activamos la pectina, que nos dará la consistencia final y permitirá una estructura no líquida. Si quieres que quede líquida, puedes no agregarla\nUna vez que hierva, introduce la mezcla a una jarra y vierte una parte en un molde.\nDespués hay que hacer un merengue con aqua faba ???",
                    "https://www.youtube.com/watch?v=u-PrzOYszH4", 1L, "Chef Demo", now));
            recipes.save(new Recipe("Masa Quebrada de Avellanas", "Masas de hoja",
                    "Master Martini y el chef Valerio Barralis presentan Tentación de Invierno elaborado con Caravella Gran Mora.",
                    "135gr Margarina Hoja Master Martini\nRalladura de una maranja\n56gr huevos\n38gr Polvo de avellanas.\n68gr Harina floja\n198gr harina floja",
                    "Son 17 minutos de vídeo",
                    "https://www.youtube.com/watch?v=Wjja1iEHAks", 1L, "Chef Demo", now + 1));
        }
        if (posts.count() == 0) {
            posts.save(new Post("¡Bienvenidos a Master Martini!",
                    "Aquí encontrarás recetas, videos técnicos y cursos para tu negocio gastronómico.",
                    "", "Marketing Demo", now));
            posts.save(new Post("Gallina de Chocolate con el chef Maurizio Frau",
                    "Observa como el chef Maurizio Frau crea una gallina de chocolate a mano paso a paso.",
                    "https://www.youtube.com/watch?v=1pTyQObs0DE", "Marketing Demo", now + 1));
        }
    }
}
