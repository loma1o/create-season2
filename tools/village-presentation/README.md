# Village presentation
Test 0.5.5 disables MCA Destiny at its server entry point, including operator invocation.
The local MCA Config getter forces Destiny flags and enableBoobs off without writing the config,
so existing AI credentials and other preferences are preserved.
The client mixins omit Genetics.BREAST sliders in the villager editor and the same gene in the interaction tooltip (1.0.1).
Other genes, relationships and saved genetics remain intact.
Build with Python build.py WORK PREVIOUS_API_ARGS using the pack's MCA 7.8.3 classpath.
Offline validation must transform these mixins together with the existing pack.
