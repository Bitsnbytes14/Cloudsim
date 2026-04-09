# VM Consolidation Algorithm Comparison

## Project Structure
```
VMConsolidation/
├── lib/
│   └── cloudsim-3.0.3.jar        ← place downloaded JAR here
├── src/
│   └── main/
│       ├── MainSimulation.java
│       ├── algorithms/
│       │   ├── FFDAllocator.java
│       │   ├── BFDAllocator.java
│       │   └── DynamicAllocator.java
│       ├── models/
│       │   ├── CustomHost.java
│       │   └── CustomVm.java
│       └── utils/
│           ├── MetricsCalculator.java
│           └── PowerModel.java
└── README.md
```

## Setup in IntelliJ IDEA

1. File → New → Project → Java → JDK 8+
2. Name it "VMConsolidation"
3. Copy all src/ files into the project src/ folder
4. Download cloudsim-3.0.3.jar and place in lib/
5. File → Project Structure → Modules → Dependencies → + → JARs/Dirs → select lib/cloudsim-3.0.3.jar
6. Right-click MainSimulation.java → Run
