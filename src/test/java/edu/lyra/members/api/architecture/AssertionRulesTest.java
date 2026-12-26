package edu.lyra.members.api.architecture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.lang.model.element.Name;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An assertion about each element of a list passes when the list is empty, and then it proves nothing. SonarCloud says
 * so too (S5841), but only after a push.
 */
class AssertionRulesTest {

    private static final Set<String> ABOUT_EACH_ELEMENT = Set.of("allMatch", "allSatisfy");

    private static final Set<String> NOT_EMPTY = Set.of(
            "isNotEmpty", "hasSize", "hasSizeGreaterThan", "contains", "containsExactly", "containsOnly",
            "containsExactlyInAnyOrder");

    @Test
    void anAssertionAboutEachElementFirstChecksThatThereAreSome() throws IOException {
        try(Stream<Path> files = Files.walk(Path.of("src/test/java"))) {
            final List<Path> tests = files.filter(file -> file.toString().endsWith("Test.java")).toList();
            assertThat(tests).isNotEmpty();
            assertThat(offences(tests)).isEmpty();
        }
    }

    @Test
    void theRuleSeesTheWholeChainAndNothingElse(@TempDir final Path directory) throws IOException {
        final Path file = Files.writeString(directory.resolve("Sample.java"), """
                class Sample {{
                    assertThat(names).allSatisfy(name -> assertThat(name).isNotEmpty());
                    assertThat(names).as("names").allMatch(String::isBlank);
                    assertThat(names).isNotEmpty().as("names").allSatisfy(name -> check(name));
                    names.stream().allMatch(String::isBlank);
                }}
                """);
        assertThat(offences(List.of(file))).containsExactly("Sample.java:2 allSatisfy", "Sample.java:3 allMatch");
    }

    private static List<String> offences(final List<Path> sources) throws IOException {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final List<String> offences = new ArrayList<>();
        try(StandardJavaFileManager files = compiler.getStandardFileManager(null, null, null)) {
            final JavacTask task = (JavacTask) compiler.getTask(null, files, null, List.of("-proc:none"), null,
                                                                files.getJavaFileObjectsFromPaths(sources));
            for(final CompilationUnitTree unit : task.parse()) {
                new Calls(unit, Trees.instance(task).getSourcePositions(), offences).scan(unit, null);
            }
        }
        return offences;
    }

    private static final class Calls extends TreeScanner<Void, Void> {

        private final CompilationUnitTree unit;
        private final SourcePositions positions;
        private final List<String> offences;

        private Calls(final CompilationUnitTree unit, final SourcePositions positions, final List<String> offences) {
            this.unit      = unit;
            this.positions = positions;
            this.offences  = offences;
        }

        @Override
        public Void visitMethodInvocation(final MethodInvocationTree call, final Void unused) {
            final List<String> chain = chain(call);
            if(ABOUT_EACH_ELEMENT.contains(chain.getFirst()) && "assertThat".equals(chain.getLast())
               && chain.stream().noneMatch(NOT_EMPTY::contains)) {
                final String file = Path.of(this.unit.getSourceFile().getName()).getFileName().toString();
                final long line = this.unit.getLineMap().getLineNumber(
                        this.positions.getStartPosition(this.unit, call));
                this.offences.add("%s:%d %s".formatted(file, line, chain.getFirst()));
            }
            return super.visitMethodInvocation(call, unused);
        }

        /** The names of the methods, from the last call back to the first. */
        private static List<String> chain(final MethodInvocationTree call) {
            final List<String> names = new ArrayList<>();
            ExpressionTree next = call;
            while(next instanceof MethodInvocationTree method) {
                final ExpressionTree select = method.getMethodSelect();
                next = select instanceof MemberSelectTree member ? member.getExpression() : null;
                final Name name = select instanceof MemberSelectTree member ? member.getIdentifier()
                                                                            : ((IdentifierTree) select).getName();
                names.add(name.toString());
            }
            return names;
        }

    }

}
