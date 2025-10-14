## **前言：我们的架构哲学与目标**

### **1. 总述**

欢迎阅读我们团队的后端架构核心规范。本文档是我们构建现代化微服务系统的统一蓝图和“共同语言”。它并非一套僵化的规则，而是一种**思想框架**，旨在指导我们构建出能够从容应对业务变化的、健壮且易于维护的系统。

在现代软件工程中，最大的挑战并非技术本身，而是如何管理不断增长的**业务复杂性**。本规范的核心目标正是：**通过精良的架构设计，将快速变化的业务逻辑与相对稳定的技术实现进行解耦，从而驯服复杂性，让软件的生命力更持久。**

### **2. 核心设计原则**

- **2.1. 领域驱动设计 (Domain-Driven Design, DDD) 优先**: 我们坚信，优秀的软件是业务领域的直接反映。代码应该成为业务专家、产品经理和开发者之间沟通的桥梁。因此，我们将首先投入精力去理解和建模业务，让代码说“业务的语言”，而不是“技术的语言”。
- **2.2. 命令查询职责分离 (Command Query Responsibility Segregation, CQRS)**: 我们认识到，改变系统状态（写/命令）和查询系统状态（读/查询）是两种目标截然不同的操作。“写”操作追求的是数据的一致性和业务规则的正确性；而“读”操作追求的是高效、灵活地满足前端多变的展示需求。将它们的技术实现路径分离开，能让我们在不牺牲一致性的前提下，获得极致的查询性能。
- **2.3. 事件驱动架构 (Event-Driven Architecture, EDA)**: 我们主张，微服务之间应是“谦虚”的合作者，而非“傲慢”的指挥官。服务间应通过异步的**领域事件**进行合作（“我完成了某件事，有兴趣的可以听听”），而非紧耦合的直接远程调用（“你必须为我做某件事”）。这使得我们的系统更具弹性、可扩展性和容错性。

---

## **第一章：战略设计：划分服务边界 (限界上下文)**

### **1.1. 总述**

战略设计是架构的“城市规划”阶段。在建造任何一栋建筑（微服务）之前，我们必须先规划好整个城市的宏观布局和功能分区。本章的核心任务是，将庞大而模糊的业务领域，分解为一个个边界清晰、职责单一的**限界上下文 (Bounded Context)**。这个边界定义了模型的适用范围，也成为了我们微服务划分的黄金标准。**做对战略设计，意味着我们从一开始就走在了正确的道路上。**

### **1.2. 划分原则与示例**

- **1.2.1. 依据通用语言 (Ubiquitous Language)**
    - **规范**: 寻找业务中词汇含义发生变化的“断裂点”，作为划分边界的信号。
    - **示例**: 在我们的担保业务中，“客户”这个词在不同部门有不同含义。
        - **贷前团队**关心“客户”的“营销渠道”、“意向等级”，其模型可称为`ProspectiveCustomer`。
        - **风控团队**关心“客户”的“信用评分”、“负债历史”，其模型可称为`RiskProfile`。
        - **贷后团队**关心“客户”的“联系方式”、“还款能力”，其模型可称为`Debtor`。
        - 这表明，`贷前上下文`、`风控上下文`、`贷后上下文`是三个独立的限界上下文。
- **1.2.2. 依据业务能力**
    - **规范**: 将系统按其提供的核心业务能力进行划分，这是最推荐的方式。
    - **示例**: 我们的担保业务系统可以被划分为：
        - `guarantee-contract-service`: **担保合同服务**，负责合同创建、履约、还款等核心流程。
        - `product-plan-service`: **产品方案服务**，负责担保产品的设计、定价、额度管理。
        - `customer-service`: **客户关系服务**，负责客户信息的维护和360视图。
        - `risk-control-service`: **风控服务**，提供信用评估和反欺诈能力。
- **1.2.3. 建立上下文映射图 (Context Map)**
    - **规范**: 明确服务间的依赖关系和集成模式。
    - **示例**: `担保合同服务`（下游客户）需要获取`产品方案服务`（上游供应商）的方案信息。为防止`产品方案服务`复杂的模型污染`担保合同服务`，我们在`担保合同服务`中建立一个**防腐层 (ACL)**。这个ACL层负责调用产品方案服务的API，并将其返回的复杂数据，转换为`担保合同服务`内部干净、简单的`ProductPlanRule`值对象。

---

## **第二章：核心战术模式：构建健壮的领域核心**

### **2.1. 总述**

如果说战略设计是“城市规划”，那么战术设计就是“单体建筑设计”。本章是整个规范的**心脏**，聚焦于单个限界上下文**内部**的模型与代码实现。我们将深入探讨如何使用DDD最强大的武器——**聚合（Aggregate）**，并围绕它解决我们在真实业务中遇到的核心挑战，构建出既能反映业务，又坚不可摧的领域核心。

### **2.2. 核心模式与示例**

- **2.2.1. 核心模式一：聚合根的充血模型 (The Rich Aggregate Root)**
    
    - **规范**: 聚合根必须是“充血”的，即一个不仅包含数据，更封装了操作这些数据的所有业务规则和行为的智能对象。严禁创建只有`get/set`方法的“贫血”模型。
        
    - **示例**: 以`担保合同`聚合根为例。
        
        ```java
        // 反例：贫血模型，逻辑暴露在外部的Service中
        public class AnemicGuaranteeContract {
            private ContractStatus status;
            public void setStatus(ContractStatus status) { this.status = status; }
            public ContractStatus getStatus() { return this.status; }
        }
        // 在某个Service中: if(contract.getStatus() == ...){ contract.setStatus(...); }
        
        // 正例：充血模型，封装了“结清”这一业务行为
        public class GuaranteeContract { // 聚合根
            private ContractStatus status;
            private Money balance;
        
            // 没有公共的setStatus方法
            public void payOff() {
                if (this.status != ContractStatus.ACTIVE) {
                    throw new BusinessRuleException("只有生效中的合同才能被结清");
                }
                if (!this.balance.isZero()) {
                    throw new BusinessRuleException("合同尚有余额，无法结清");
                }
                this.status = ContractStatus.PAID_OFF;
                this.registerEvent(new ContractPaidOffEvent(this.id));
            }
        }
        
        ```
        
- **2.2.2. 核心模式二：聚合的设计原则与边界划分**
    
    - **规范**: 设计小聚合；聚合之间通过ID引用；聚合根是唯一入口。
        
    - **示例**: 在`担保合同`聚合中，它不直接包含`产品方案`对象。
        
        ```java
        public class GuaranteeContract { // 聚合根
            private Long id;
            private Long productPlanId; // 正确：通过ID引用另一个聚合
            // private ProductPlan plan; // 错误：严禁直接对象引用，会形成“巨无霸”聚合
        }
        
        ```
        
- **2.2.3. 核心挑战与解决方案**
    
    - **挑战一：跨聚合业务逻辑**
        
        - **规范**: 采用**Saga模式**，通过**资源预留+补偿机制**实现最终一致性。严禁在一个数据库事务中同时修改两个聚合。
        - **示例**: `GuaranteeApplicationService`中处理“创建合同”时：
            1. 先在一个独立的、短暂的事务中调用`ProductPlanService.reserveCredit()`，尝试预留产品额度。
            2. 如果预留成功，再在主事务中创建`担保合同`。
            3. 如果后续创建合同的业务逻辑失败（例如，风控检查不通过），则必须在`catch`块中调用`ProductPlanService.releaseCredit()`进行**补偿**，将额度还回去。
    - **挑战二：高并发修改**
        
        - **规范**: 强制使用**乐观锁**。为聚合根数据表增加`version`字段，并在`UPDATE`时校验。
            
        - **示例**: 在`GuaranteeContractMapper.xml`的`update`语句中：`Repository`的实现类必须检查`update`返回的影响行数，若为0则向上抛出`OptimisticLockingFailureException`。
            
            ```xml
            UPDATE guarantee_contracts
            SET balance = #{balance}, version = version + 1
            WHERE id = #{id} AND version = #{version}
            
            ```
            
    - **挑战三：读/写性能矛盾**
        
        - **规范**: 严格执行**CQRS**。写操作加载完整聚合，读操作走专用查询路径。
        - **示例**:
            - **写路径（还款）**: `GuaranteeApplicationService`调用`GuaranteeContractRepository.findById()`，该方法会加载出完整的`GuaranteeContract`对象（包含所有`还款计划`分期），以确保还款分配逻辑的正确性。
            - **读路径（查询合同列表）**: `GuaranteeQueryService`调用`GuaranteeQueryMapper.findContractSummaries()`，该Mapper直接执行一条复杂的SQL `JOIN`，返回一个只包含（合同号、客户名、状态、下个还款日）等列表所需字段的`ContractSummaryDTO`。

---

## **第三章：微服务内部架构：精密的四层洋葱模型**

### **3.1. 总述**

本章详细阐述我们代码的组织结构。它是我们核心战术模式的“容器”，通过严格的分层，将不同职责的代码隔离在不同的区域。这种分离是构建可维护、可测试、可演进系统的关键。其核心规则是：**依赖关系只能由外层指向内层**，确保了业务核心的独立与稳定。

### **3.2. 架构图示**

```
+--------------------------------------------------------------------------+
|                            Interfaces Layer                              |
|    (Controllers, MQ Listeners, WebSocket Endpoints)                      |
|                           (依赖于 Application)                             |
+--------------------------------------------------------------------------+
       |                                      ^
       v (调用)                                | (依赖注入)
+--------------------------------------------------------------------------+
|                           Application Layer                              |
|          (Application Services, DTOs)                                    |
| (负责编排，依赖于 Domain 层的接口) |
+--------------------------------------------------------------------------+
       |                                      ^
       v (调用)                                | (依赖注入)
+--------------------------------------------------------------------------+
|                              Domain Layer                                |
| (Aggregates, Entities, Value Objects, Domain Events, Repository Interfaces)|
|                     (纯粹的业务核心，无外部依赖)                          |
+--------------------------------------------------------------------------+
       ^                                      |
       | (实现)                                v (调用)
+--------------------------------------------------------------------------+
|                         Infrastructure Layer                             |
|    (Repository Impls, Mappers, POs, MQ Producers, Redis Clients)         |
|                     (依赖于 Domain 层的接口)                               |
+--------------------------------------------------------------------------+

```

### **3.3. 各层详解**

- **3.3.1. Domain Layer (领域层) - 业务的心脏**
    - **包含什么**:
        - **聚合根 (Aggregate Root)**, **实体 (Entity)**, **值对象 (Value Object)**: 业务的核心概念和状态。
        - **领域事件 (Domain Event)**: 业务过程中发生的、其他部分可能关心的事情。
        - **仓库接口 (Repository Interface)**: 定义了持久化操作的契约，如`find`, `save`。
        - **领域服务 (Domain Service)**: 当某个业务逻辑不适合放在任何一个聚合根中时（例如，涉及多个聚合的计算）。
    - **作用**: **封装和保护业务规则**。它是系统中最稳定、最有价值的部分。
    - **规范**: **[强制] 严禁包含任何Spring、MyBatis等技术框架的依赖**。
- **3.3.2. Application Layer (应用层) - 业务的协调者**
    - **包含什么**:
        - **应用服务 (Application Service)**: 每个公共方法对应一个业务用例。
        - **数据传输对象 (DTO)**: 用于与接口层进行数据交换。
    - **作用**: **编排和协调**。它像一个工作流引擎，负责接收指令，调用正确的领域对象来完成工作，然后发布结果。它不自己做决策。
    - **规范**: **[强制] 不包含任何业务规则逻辑**。负责**事务管理 (`@Transactional`)、调用Javers审计、发布领域事件**等协调性工作。
- **3.3.3. Interfaces Layer (接口层) - 系统的门面**
    - **包含什么**:
        - **RESTful Controllers**: 暴露HTTP API。
        - **MQ Listeners**: 订阅并处理来自其他服务的消息。
        - **WebSocket Endpoints**: 处理实时通信。
    - **作用**: **适配和转换**。作为系统的“翻译官”，将外部世界的不同协议和数据格式，转换为对应用层的一次次方法调用。
    - **规范**: **[强制] 只做协议转换和请求路由**，严禁包含业务流程编排。
- **3.3.4. Infrastructure Layer (基础设施层) - 技术的实现者**
    - **包含什么**:
        - **仓库实现 (Repository Implementation)**: 实现领域层定义的`Repository`接口，内部调用MyBatis Mapper。
        - **MyBatis Mappers** 和 **持久化对象 (PO)**。
        - **消息生产者 (MQ Producer)**: 实现事件发布逻辑。
        - **Redis客户端 (Redisson)**: 提供缓存和分布式锁的实现。
    - **作用**: **隔离技术复杂性**。它是所有与具体技术（数据库、消息队列、缓存等）相关的“脏活累活”的实现区。

---

## **第四章：标准目录结构与动态流程**

### **4.1. 总述**

本章将抽象的架构映射到具体的工程目录，并通过一个“补录凭-证”的实例，动态地展示一个请求如何在各层、各组件之间流动。这是将理论付诸实践的演练场。

### **4.2. 目录结构**

```
guarantee-service/
└── src/main/java/com/company/guarantee/
    ├── GuaranteeServiceApplication.java   # Spring Boot启动类
    │
    ├── application/                     # 应用层
    │   ├── dto/                         # 数据传输对象
    │   └── service/                     # 应用服务
    │
    ├── domain/                          # 领域层
    │   ├── contract/                    # 按业务聚合划分模块
    │   │   ├── model/                   # 核心模型：聚合根、实体、值对象
    │   │   ├── event/                   # 领域事件
    │   │   └── repository/              # 仓库接口
    │   └── plan/                        # 另一个聚合
    │
    ├── infrastructure/                  # 基础设施层
    │   ├── persistence/                 # 持久化相关实现
    │   │   ├── mybatis/
    │   │   │   ├── mapper/              # MyBatis Mapper接口
    │   │   │   └── po/                  # 持久化对象
    │   │   └── repository/              # 仓库接口的实现类
    │   ├── messaging/                   # 消息相关实现
    │   └── ...                          # 其他技术实现
    │
    └── interfaces/                      # 接口层
        ├── controller/                  # RESTful API 控制器
        └── listener/                    # MQ消息监听器

```

### **4.3. 一个请求的生命周期：补录凭证**

本节以一个完整的“补录凭-证”业务场景为例，生动地展示一个请求如何在我们的架构中流动和被处理。

- **第一幕: 请求的到达 (位于 `interfaces` 层)**
    - **时间**: T0
    - **触发**: 会计张三在前端页面提交补录申请，一个HTTP `POST`请求到达 **`interfaces/controller/GuaranteeContractController.java`** 的 `addVoucher` 方法。
    - **动作**:
        1. Spring MVC框架将请求的JSON Body自动反序列化为 **`application/dto/AddVoucherRequestDTO.java`** 对象。
        2. `addVoucher`方法接收到`contractId`路径变量和`AddVoucherRequestDTO`对象。
        3. 作为“前台接待员”，它只做一件事：立即调用应用层 **`application/service/GuaranteeApplicationService.java`** 的 `recordNewLoanVoucher` 方法，将所有必要的业务信息（合同ID、DTO、操作员“zhangsan”）传递过去。
    - **职责体现**: 接口层完成了协议适配（HTTP -> Java方法调用），但未涉及任何业务流程。
- **第二幕: 流程的编排 (位于 `application` 层)**
    - **时间**: T1
    - **触发**: **`GuaranteeApplicationService`** 的 `recordNewLoanVoucher` 方法被调用。
    - **动作**: 作为“工作流总监”，它严格按照预定流程（SOP）执行：
        1. **开启事务**: 方法入口的`@Transactional`注解自动开启一个数据库事务，确保后续所有操作的原子性。
        2. **加载聚合**: 调用 **`domain/contract/repository/GuaranteeContractRepository.java`** 接口的 `findById(contractId)` 方法。它期待得到一个**完整的、立即可用**的`GuaranteeContract`聚合根对象。
        3. **委托业务**: 调用`guaranteeContract`聚合根对象的 `recordNewLoanVoucher(voucherData)` 业务方法，并将DTO中的数据转换为领域层能理解的值对象`voucherData`传入。**这是整个流程中业务逻辑的核心触发点。**
        4. **保存聚合**: 将变更后的`guaranteeContract`对象传递给 `GuaranteeContractRepository` 接口的 `save()` 方法。
        5. **审计记录**: 调用`Javers`实例的 `commit("zhangsan", savedContract)` 方法，记录下本次变更的快照和操作人。
        6. **提交事务**: 方法正常执行完毕，`@Transactional`自动提交事务，所有数据库变更生效。
    - **职责体现**: 应用服务编排了整个用例，但自身不包含`if/else`等业务规则判断。
- **第三幕: 专家的智慧 (位于 `domain` 层)**
    - **时间**: T2 (在`ApplicationService`调用时)
    - **触发**: **`domain/contract/model/GuaranteeContract.java`** 聚合根的 `recordNewLoanVoucher` 方法被执行。
    - **动作**: 作为“业务专家”，它开始执行真正的业务逻辑：
        1. **规则校验**: 它基于**自身的状态**进行多项内部校验：`if (this.status == ContractStatus.PAID_OFF) { throw ... }`, `if (this.balance.add(amount).isGreaterThan(this.totalLimit)) { throw ... }`。
        2. **状态变更**: 所有校验通过后，它开始修改自己的内部状态：
            - 创建一个新的 **`domain/contract/model/LoanVoucher.java`** 实体。
            - 将新实体添加到自己的`vouchers`列表中。
            - 使用 **`domain/contract/model/Money.java`** 值对象来安全地进行金额计算，并更新自己的`balance`。
    - **职责体现**: 业务的复杂性被完美地封装在领域模型内部。它对外部世界（特别是数据库）一无所知，保证了业务逻辑的纯粹性和高度可测试性。
- **第四幕: 幕后的苦力 (位于 `infrastructure` 层)**
    - **时间**: T1.5 (执行`findById`) 和 T2.5 (执行`save`)
    - **触发**: **`infrastructure/persistence/repository/GuaranteeContractRepositoryImpl.java`** 被应用服务调用。
    - **动作 (`findById`)**:
        1. “档案管理员”接到指令，调用 **`infrastructure/persistence/mybatis/mapper/GuaranteeContractMapper.java`** 中的`findContractPOById()`和`findVoucherPOsByContractId()`方法。
        2. `Mapper`执行SQL，从数据库获取 **`...po/GuaranteeContractPO`** 和 `List<LoanVoucherPO>`。
        3. `RepositoryImpl`的核心职责是**组装**：它将这些扁平的、贫血的PO对象，转换并构建成一个结构完整、有业务行为的`GuaranteeContract`领域对象，返回给应用层。
    - **动作 (`save`)**:
        1. 接收到应用层传递来的、已变更的`GuaranteeContract`领域对象。
        2. 核心职责是**拆解**：分析领域对象的变化（根的余额变了？凭证列表是新增还是修改？），并将其转换为对PO的操作。
        3. 调用`GuaranteeContractMapper`中的`updateContractPO()`和`insertVoucherPO()`等方法，将变更持久化到数据库。
    - **职责体现**: 基础设施层处理了所有与数据库交互的“脏活累活”，是领域模型与物理存储之间的“翻译官”和“隔离带”。

---

## **第五章：核心技术规范细则**

### **5.1. 总述**

本章是开发人员的日常编码检查清单，它将宏观的架构原则，细化为具体、可执行的技术实现标准。

### **5.2. 技术实施要点**

- **持久化 (MyBatis)**: 仓库负责聚合的完整性；Mapper只操作PO。
- **并发控制**: 强制使用`version`字段实现乐观锁。
- **CQRS**: 写操作走领域模型，读操作走专用查询。
- **异常处理**: 使用`@RestControllerAdvice`提供统一的错误响应。
- **领域事件 (RocketMQ)**: 使用`@TransactionalEventListener`保证事件在事务成功后发送。

---

## **第六章：命名规范**

### **6.1. 总述**

清晰、统一的命名是代码可读性和自解释性的基石，是消除误解、提升团队协作效率的最低成本、最高回报的投入。本章定义了我们在整个项目中的命名约定，所有代码必须严格遵守。基本原则是：**名副其所，见名知意，并且通过命名就能清晰地识别出组件的类型和其所属的架构分层。**

### **6.2. 核心对象命名**

|对象类型|所属包|职责与规范|正例|
|---|---|---|---|
|**领域对象**|`domain...model`|**充血模型**，封装业务逻辑。直接使用业务名词命名。|`GuaranteeContract`, `Money`|
|**持久化对象 (PO)**|`infrastructure...po`|**贫血模型**，与数据表映射。**必须存在**以隔离持久化细节。命名为`领域对象名 + PO`。|`GuaranteeContractPO`|
|**数据传输对象 (DTO)**|`application.dto`|**贫血模型**，为API定制。以`DTO`为后缀。请求DTO表述动作，响应DTO表述内容。|`AddVoucherRequestDTO`, `ContractDetailsDTO`|

### **6.3. 类/接口命名**

|类型|所属分层|命名约定|正例|
|---|---|---|---|
|**Controller**|`interfaces`|`业务领域 + Controller`|`GuaranteeContractController`|
|**应用服务**|`application`|`业务领域 + ApplicationService`|`GuaranteeApplicationService`|
|**查询服务**|`application`|`业务领域 + QueryService`|`GuaranteeQueryService`|
|**仓库接口**|`domain`|`聚合根 + Repository`|`GuaranteeContractRepository`|
|**仓库实现**|`infrastructure`|`聚合根 + RepositoryImpl`|`GuaranteeContractRepositoryImpl`|
|**Mapper接口**|`infrastructure`|`操作的PO + Mapper`|`GuaranteeContractMapper`|
|**领域事件**|`domain`|`聚合根+过去式动词+Event`|`ContractCreatedEvent`, `RepaymentMadeEvent`|

### **6.4. 方法与参数命名**

### **6.4.1. 方法命名：按分层区分职责**

|分层|职责|命名风格|示例|
|---|---|---|---|
|**`interfaces` (Controller)**|描述HTTP动作|RESTful风格，与注解匹配|`getContractDetails()`, `addVoucher()`|
|**`application` (Service)**|描述业务用例|动词短语，反映用户意图|`createContract()`, `processRepayment()`|
|**`domain` (Aggregate)**|**描述业务规则**|**强业务意图动词，无技术词汇**|`payOff()`, `cancel()`, `makePayment()`, `isOverdue()`|
|**`infrastructure` (Repo/Mapper)**|描述持久化操作|`find...`, `save`, `insert...`, `update...`|`findById()`, `save()`, `insertContractPO()`|

### **6.4.2. 方法参数命名**

|分层|参数类型|命名规范|示例|
|---|---|---|---|
|**`interfaces` (Controller)**|`@PathVariable`, `@RequestParam` (简单类型)|小驼峰，清晰表意|`getContractDetails(@PathVariable Long contractId)`|
||`@RequestBody` (复杂类型)|`dto` 或 `request`|`addVoucher(@RequestBody AddVoucherRequestDTO dto)`|
|**`application` (Service)**|简单类型 (ID, 操作员等)|小驼峰，与Controller层保持一致|`processRepayment(Long contractId, String operator)`|
||复杂类型 (DTO)|`dto` 或 `command`|`createContract(CreateContractCommand command)`|
|**`domain` (Aggregate)**|**[强制]** 值对象或实体|**小驼峰，使用完整的领域词汇**|`makePayment(PaymentDetails details)` <br> `cancel(CancelReason reason)`|
|||**严禁**将DTO直接传入领域层|**反例**: `makePayment(RepaymentRequestDTO dto)`|
|**`infrastructure` (Repository)**|领域对象或ID|`aggregate`, `id`|`save(GuaranteeContract contract)`, `findById(Long id)`|
|**`infrastructure` (Mapper)**|PO或ID|`po`, `id`|`updateContractPO(GuaranteeContractPO po)`|

### **6.5. 数据库命名**

|元素|命名约定|正例|
|---|---|---|
|**表名**|`名词复数_小写_下划线`|`guarantee_contracts`, `loan_vouchers`|
|**字段名**|`小写_下划线`|`customer_name`, `due_date`, `interest_rate`|
|**主键**|`id`|-|
|**外键**|`关联表名(单数)_id`|`guarantee_contract_id`|
|**索引**|`idx_` (普通), `uk_` (唯一)|`idx_customer_name`, `uk_voucher_number`|

---

## **结语**

本规范是我们构建高质量软件的共同契约。它尤其强调了**通过充血的聚合根来封装业务复杂性**，并提供了一系列经过验证的**核心战术模式**来解决现实世界中的并发、性能和跨服务协作问题。掌握并践行这些原则，将是我们打造卓越系统的关键。