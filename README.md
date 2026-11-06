# Merge Gits

This tool enables creating a commit in a repository that contains the code from another repository. Any subsequent commit will therefore appear as an evolution of the code from the first repository.

> **Note:** This tool is part of a broader toolkit for managing classes with GitHub Classroom. For an overview and to see how this fits in, check out the [main repository](https://github.com/raul-izquierdo/classroom-tools).


## Problem

This tool is designed for a very specific educational context. In this context, students are given a design exercise and provided with initial code to improve. After some time, they are given the solution and it is desired that students can easily see what has changed between the initial code and the solution.

Although initially it was considered to provide each class with a single repository with two branches (one for the initial code and another for the solution), it was discarded because students could see the solution simply by switching branches. Therefore, it was decided to create two independent repositories for each class (initial code and solution).

However, this posed the problem that when receiving the solution, the student could not easily see what sources had changed in the solution, since both repositories were independent and there was no relationship between them in Git.

## Solution

The ideal solution would be for the solution repository to have in a previous commit the code from the initial repository. That is, the solution repository would have two commits:
- The first one would be the same code as the initial repository.
- The second one would be the solution code.

Although this makes it easy to see what has changed between both commits, it is very cumbersome to do manually, as you have to rebuild the commit history of the solution repository each time the initial repository code changes. And this was a situation that occurred frequently, since the initial code was usually modified each year with small refactorings, comments, etc.

This tool aims to automate this process. Each time it is executed:
- It reads the current code from the initial repository.
- It rewrites the commit history of the solution repository by creating a single commit with the initial code.

This way, once the differences have been reviewed, you only need to make a commit in the solution repository to have the evolution of the code from the initial code to the solution.

Note that the tool **does not make the second commit** (the solution one). Although the original version did, it now leaves the solution in the staging area so the user can review the changes before making the commit.

It should be clear that the only thing this tool modifies is the ".git" folder of the solution repository.

**NOTE:** The initial repository must have no staged, unstaged, or untracked changes. Commit or remove them before running the merge; ignored files do not prevent it.

## Usage

### 1. **Command Line Arguments** (Highest Priority)

Use explicit paths and commit message:

```bash
java -jar merge-gits.jar \
  -i /path/to/initial/repo \
  -s /path/to/solution/repo \
  -m "Your commit message"
```

**Options:**
- `-i, --initial <path>` — Path to the initial (source) repository
- `-s, --solution <path>` — Path to the solution (target) repository (defaults to the current directory when omitted)
- `-m, --message <message>` — Commit message for the initial code commit in the solution repo (default: "initial code")

### 2. **Properties File** (Second Priority)

Create `merge-gits.properties` in your solution repository directory (_or create it via the GUI_):

```properties
initialRepository=/path/to/initial/repo
initialMessage=Your commit message
```

Place the file in the solution repository directory (the directory containing the `.git` of the solution). When the app reads the file, it assumes that directory is the solution repository.

Run from the solution directory:

```bash
cd /path/to/solution/repo
java -jar /path/to/merge-gits.jar
```

The application will automatically load paths from the properties file.

**Automatic `.gitignore` Management:**
- First run will prompt to add `merge-gits.properties` to `.gitignore`
- Choose "Yes" to prevent committing sensitive repository paths
- Subsequent runs will use the saved configuration silently

### 3. **Graphical Interface** (Fallback)

If no CLI arguments or properties file is found, a GUI window will open:

1. Enter the **Initial Repository Path** (the source code)
2. Enter the **Solution Repository Path** (where code will be merged)
3. Optionally modify the **Initial Message** (default: "initial code")
4. Click **Save** to create `merge-gits.properties` in the solution repo (only the initial repo and message are stored) and optionally add it to `.gitignore`. Future runs from that directory will load the config automatically.
5. Click **Start** to proceed to merge the repositories.


## License

Copyright © 2026 Raul Izquierdo Castanedo

This project is licensed under the terms in the [LICENSE](LICENSE) file.
