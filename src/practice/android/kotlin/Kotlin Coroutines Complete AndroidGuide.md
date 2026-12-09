# Kotlin Coroutines for Android --- Complete Interview & Practical Guide

**Audience:** Senior Android Engineer / Lead Android Engineer\
**Focus:** Kotlin, Android lifecycle, Jetpack Compose, architecture,
testing, performance, and interview preparation.

------------------------------------------------------------------------

## Table of contents

1.  [What coroutines solve](#1-what-coroutines-solve)
2.  [Coroutine fundamentals](#2-coroutine-fundamentals)
3.  [Suspending functions](#3-suspending-functions)
4.  [Coroutine builders](#4-coroutine-builders)
5.  [Coroutine context and
    dispatchers](#5-coroutine-context-and-dispatchers)
6.  [Structured concurrency and Job
    hierarchy](#6-structured-concurrency-and-job-hierarchy)
7.  [Cancellation and timeouts](#7-cancellation-and-timeouts)
8.  [Exception handling](#8-exception-handling)
9.  [async, await, and parallel work](#9-async-await-and-parallel-work)
10. [CoroutineScope and lifecycle-aware
    scopes](#10-coroutinescope-and-lifecycle-aware-scopes)
11. [Flow fundamentals](#11-flow-fundamentals)
12. [StateFlow and SharedFlow](#12-stateflow-and-sharedflow)
13. [Flow operators](#13-flow-operators)
14. [Cold flows, hot flows, and
    channelFlow](#14-cold-flows-hot-flows-and-channelflow)
15. [Channels and select](#15-channels-and-select)
16. [Concurrency, synchronization, and shared
    state](#16-concurrency-synchronization-and-shared-state)
17. [Android architecture patterns](#17-android-architecture-patterns)
18. [Jetpack Compose integration](#18-jetpack-compose-integration)
19. [WorkManager and long-running
    work](#19-workmanager-and-long-running-work)
20. [Coroutine testing](#20-coroutine-testing)
21. [Debugging, performance, and common
    mistakes](#21-debugging-performance-and-common-mistakes)
22. [Senior-level design scenarios](#22-senior-level-design-scenarios)
23. [Interview questions and model
    answers](#23-interview-questions-and-model-answers)
24. [Quick revision sheet](#24-quick-revision-sheet)

------------------------------------------------------------------------

# 1. What coroutines solve

A coroutine is a **cooperatively scheduled unit of work that can suspend
without blocking the underlying thread**. Kotlin coroutines make
asynchronous and concurrent code easier to write in a sequential style.

### Blocking versus suspending

A blocking call occupies its thread until the operation completes:

``` kotlin
Thread.sleep(1_000) // Blocks the current thread
```

A suspending delay pauses the coroutine and releases the thread to do
other work:

``` kotlin
delay(1_000) // Suspends the coroutine; does not block the thread
```

A coroutine is not itself a thread. Many coroutines can run on a small
number of threads. A coroutine may resume on a different thread
depending on its dispatcher.

### Why Android needs them

Android has a main thread responsible for input handling, drawing, and
lifecycle callbacks. Long-running work on the main thread can cause jank
and Application Not Responding (ANR) errors.

Typical coroutine use cases:

-   Network requests and database operations.
-   Combining data from multiple repositories.
-   Search-as-you-type and debouncing.
-   Observing Room or DataStore.
-   Managing screen state.
-   Running cancellable work tied to a screen or ViewModel.
-   Coordinating parallel operations.

**Important:** Coroutines do not automatically make blocking code
non-blocking. A blocking API must be moved to an appropriate dispatcher
or replaced with a genuinely asynchronous API.

------------------------------------------------------------------------

# 2. Coroutine fundamentals

## 2.1 Coroutine lifecycle

A coroutine generally has:

1.  A `CoroutineScope` that defines its lifetime.
2.  A `CoroutineContext` that defines execution and other elements.
3.  A `Job` that represents its lifecycle and cancellation.
4.  A coroutine builder such as `launch` or `async`.
5.  Suspending functions that can pause and resume its execution.

``` kotlin
class ExampleViewModel : ViewModel() {

    fun load() {
        viewModelScope.launch {
            val result = repository.load()
            // Update UI state
        }
    }
}
```

The coroutine is launched in `viewModelScope`; it is cancelled when the
ViewModel is cleared.

## 2.2 Coroutine versus thread

  -----------------------------------------------------------------------
  Coroutine                           Thread
  ----------------------------------- -----------------------------------
  Lightweight unit of work            OS/runtime execution resource

  Can suspend without blocking        Blocking occupies the thread

  Many coroutines can share threads   Threads are more expensive

  Cancellation is cooperative         Thread interruption is a different
                                      mechanism

  Scheduled by coroutine dispatcher   Scheduled by OS/runtime
  -----------------------------------------------------------------------

A coroutine still needs a thread when it executes ordinary code.
Suspension is what allows the thread to be used by other work.

## 2.3 Sequential coroutine code

``` kotlin
suspend fun loadDashboard(): Dashboard {
    val profile = api.getProfile()
    val orders = api.getOrders()
    return Dashboard(profile, orders)
}
```

This is sequential: the orders request starts after the profile request
completes. If the calls are independent, they may be run concurrently
with `async`.

------------------------------------------------------------------------

# 3. Suspending functions

A function marked `suspend` may suspend its coroutine and later resume
it.

``` kotlin
suspend fun fetchUser(): User {
    return api.getUser()
}
```

### What `suspend` does not mean

-   It does not automatically run on `Dispatchers.IO`.
-   It does not create a new coroutine.
-   It does not guarantee background execution.
-   It does not mean the function is asynchronous by itself.
-   It does not make blocking code safe.

The caller must already be in a coroutine or another suspending
function.

``` kotlin
viewModelScope.launch {
    val user = repository.fetchUser()
}
```

### Suspending versus regular functions

Use a regular function for immediate, non-suspending work:

``` kotlin
fun formatName(user: User): String =
    "${user.firstName} ${user.lastName}"
```

Use `suspend` when the implementation needs to suspend:

``` kotlin
suspend fun getUser(id: String): User =
    api.getUser(id)
```

### Main-safety

A repository should ideally be main-safe: callers can invoke its
suspending functions from the main thread without risking main-thread
blocking.

``` kotlin
class UserRepository(
    private val api: UserApi,
    private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun getUser(id: String): User =
        withContext(ioDispatcher) {
            api.getUserBlocking(id)
        }
}
```

If Retrofit's suspend endpoint is already non-blocking, it usually does
not need to be wrapped in `Dispatchers.IO` merely because it is a
network request. Use `IO` for blocking I/O APIs.

------------------------------------------------------------------------

# 4. Coroutine builders

Coroutine builders create coroutines. The three most commonly discussed
are `launch`, `async`, and `runBlocking`.

## 4.1 launch

`launch` starts a coroutine and returns a `Job`. It is used when the
caller does not need a returned value.

``` kotlin
val job: Job = viewModelScope.launch {
    repository.refresh()
}

job.cancel()
```

Use it for:

-   UI actions.
-   Refresh operations.
-   Collecting a Flow.
-   Side-effecting work whose result is communicated elsewhere, such as
    through `StateFlow`.

A `launch` block returns `Unit`.

## 4.2 async

`async` starts a coroutine and returns `Deferred<T>`, which is a Job
with a result.

``` kotlin
val deferred: Deferred<User> = viewModelScope.async {
    repository.getUser()
}

val user: User = deferred.await()
```

Use `async` when you need a result and want to overlap independent work.

`await()` suspends until the result is available. It does not block the
thread.

## 4.3 runBlocking

`runBlocking` blocks the current thread until its coroutine completes.

``` kotlin
fun main() = runBlocking {
    delay(500)
    println("Finished")
}
```

Typical uses:

-   Small JVM command-line entry points.
-   Some tests or bridging code where blocking is intentional.

Avoid `runBlocking` in Android UI code. Calling it on the main thread
can freeze the UI and cause ANRs.

## 4.4 withContext

`withContext` suspends the current coroutine, executes a block with a
modified context, and returns the result.

``` kotlin
suspend fun readFile(): String =
    withContext(Dispatchers.IO) {
        File("notes.txt").readText()
    }
```

It is not a replacement for every `launch`. It is commonly used to
change dispatcher or context while preserving the caller's structured
execution.

## 4.5 Comparison

  -----------------------------------------------------------------------------
  Builder/API         Returns          Blocks caller thread? Typical purpose
  ------------------- ---------------- --------------------- ------------------
  `launch`            `Job`                               No Fire-and-observe
                                                             work

  `async`             `Deferred<T>`                       No Concurrent result

  `runBlocking`       Result of block                    Yes Blocking bridge /
                                                             JVM entry

  `withContext`       Block result                        No Context switch /
                                                             scoped work

  `coroutineScope`    Block result                        No Create a
                                                             structured child
                                                             scope

  `supervisorScope`   Block result                        No Isolate child
                                                             failures
  -----------------------------------------------------------------------------

------------------------------------------------------------------------

# 5. Coroutine context and dispatchers

A `CoroutineContext` is a set of elements that configure a coroutine.
Common elements include:

-   `Job`: lifecycle and cancellation.
-   `CoroutineDispatcher`: where coroutine code is executed.
-   `CoroutineName`: useful for debugging.
-   `CoroutineExceptionHandler`: handles certain uncaught coroutine
    exceptions.

## 5.1 Dispatchers

### Dispatchers.Main

Used for Android UI work. It is appropriate for updating UI state and
interacting with main-thread-confined APIs.

``` kotlin
viewModelScope.launch(Dispatchers.Main) {
    uiState.value = UiState.Loaded(data)
}
```

`viewModelScope` already uses Main by default, so explicitly passing
`Dispatchers.Main` is usually unnecessary.

### Dispatchers.IO

Designed for blocking I/O operations such as:

-   Blocking file APIs.
-   Blocking database drivers.
-   Blocking network clients.
-   Reading or writing streams.

``` kotlin
val contents = withContext(Dispatchers.IO) {
    file.readText()
}
```

### Dispatchers.Default

Designed for CPU-intensive work:

-   Sorting large collections.
-   Parsing large payloads.
-   Image transformations.
-   Expensive calculations.

``` kotlin
val sorted = withContext(Dispatchers.Default) {
    records.sortedBy { it.timestamp }
}
```

### Dispatchers.Unconfined

Starts in the caller thread until the first suspension and may resume in
a thread selected by the suspending operation. It is specialized and
generally not suitable for normal Android application code.

### Main.immediate

When already on the main thread, it may execute immediately rather than
dispatching through the event queue. It is useful in specialized cases
but should not be selected casually.

## 5.2 Choosing a dispatcher

  -----------------------------------------------------------------------
  Work                                Recommended dispatcher
  ----------------------------------- -----------------------------------
  Update Compose/UI state             Main

  Blocking file read                  IO

  Blocking legacy database call       IO

  CPU-heavy sorting                   Default

  JSON parsing that is measurably     Default
  expensive                           

  Retrofit suspend endpoint           Usually caller context; client
                                      handles async I/O

  Room suspend query                  Usually caller context; Room
                                      manages its execution
  -----------------------------------------------------------------------

Do not switch every repository function to `IO` by habit. Identify
whether the implementation blocks or performs CPU-intensive work.

## 5.3 Inject dispatchers

Inject dispatchers to make code testable and avoid hard-coding execution
policy.

``` kotlin
class DefaultDispatchers(
    val io: CoroutineDispatcher = Dispatchers.IO,
    val default: CoroutineDispatcher = Dispatchers.Default,
    val main: CoroutineDispatcher = Dispatchers.Main
)

class ReportRepository(
    private val dispatchers: DefaultDispatchers
) {
    suspend fun buildReport(items: List<Item>): Report =
        withContext(dispatchers.default) {
            calculateReport(items)
        }
}
```

In a larger app, use a dispatcher qualifier with Hilt rather than
passing a container everywhere.

``` kotlin
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object CoroutineModule {

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
```

------------------------------------------------------------------------

# 6. Structured concurrency and Job hierarchy

Structured concurrency means child coroutines are tied to a parent
scope. The parent waits for its children, and cancellation propagates
down the hierarchy.

It prevents work from becoming detached and difficult to manage.

## 6.1 Parent-child relationship

``` kotlin
viewModelScope.launch {
    launch {
        repository.loadProfile()
    }

    launch {
        repository.loadOrders()
    }
}
```

The outer coroutine is the parent. The two inner coroutines are
children. The parent does not complete until its children complete.

## 6.2 coroutineScope

`coroutineScope` creates a lexical scope and waits for all its children.

``` kotlin
suspend fun loadScreen(): ScreenData = coroutineScope {
    val profile = async { repository.getProfile() }
    val orders = async { repository.getOrders() }

    ScreenData(
        profile = profile.await(),
        orders = orders.await()
    )
}
```

If a child fails with a non-cancellation exception, the scope fails and
cancels its other children.

## 6.3 supervisorScope

`supervisorScope` prevents one child failure from automatically
cancelling its sibling coroutines.

``` kotlin
suspend fun loadIndependentSections() = supervisorScope {
    launch {
        runCatching { repository.loadRecommendations() }
            .onSuccess(::showRecommendations)
            .onFailure(::logError)
    }

    launch {
        runCatching { repository.loadRecentItems() }
            .onSuccess(::showRecentItems)
            .onFailure(::logError)
    }
}
```

Use it when tasks are independent and one failure should not invalidate
the others. Each child still needs an appropriate error-handling
strategy.

## 6.4 Job states

A Job moves through lifecycle states conceptually:

-   New.
-   Active.
-   Completing.
-   Completed.
-   Cancelling.
-   Cancelled.

Useful properties include:

``` kotlin
job.isActive
job.isCompleted
job.isCancelled
```

`cancel()` requests cancellation. Cancellation is cooperative, so the
coroutine must reach a cancellation-aware suspension point or explicitly
check its state.

## 6.5 Job versus SupervisorJob

-   `Job`: child failure normally cancels the parent and siblings.
-   `SupervisorJob`: a child failure does not automatically cancel its
    siblings.
-   A parent cancellation still propagates to supervisor children.

Do not create an unrelated `Job()` inside a ViewModel or repository just
to launch work. It can break the intended parent-child lifecycle.

------------------------------------------------------------------------

# 7. Cancellation and timeouts

Cancellation is a core feature, not an optional cleanup detail.

## 7.1 Cancellation propagation

``` kotlin
val job = scope.launch {
    repeat(100) {
        delay(100)
        println("Working: $it")
    }
}

job.cancel()
```

`delay` is cancellable, so cancellation is observed while suspended.

## 7.2 Cooperative cancellation in CPU loops

A CPU-bound loop that never suspends may not notice cancellation.

Incorrect:

``` kotlin
suspend fun calculate(): Long {
    var total = 0L
    for (i in 0..1_000_000_000) {
        total += i
    }
    return total
}
```

Better:

``` kotlin
suspend fun calculate(): Long = withContext(Dispatchers.Default) {
    var total = 0L

    for (i in 0..1_000_000_000) {
        if (i % 10_000 == 0) {
            ensureActive()
        }
        total += i
    }

    total
}
```

Other options include `yield()` or checking `isActive`.

## 7.3 CancellationException

Cancellation is represented by `CancellationException`. Do not swallow
it accidentally.

Dangerous:

``` kotlin
try {
    repository.load()
} catch (e: Exception) {
    return fallbackValue
}
```

This catches cancellation too. Better:

``` kotlin
try {
    repository.load()
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    return fallbackValue
}
```

Or use a `catch` block that handles only the expected error types.

## 7.4 withTimeout and withTimeoutOrNull

``` kotlin
val result = withTimeout(3_000) {
    repository.load()
}
```

`withTimeout` cancels the block and throws
`TimeoutCancellationException` if the timeout expires.

``` kotlin
val result: Data? = withTimeoutOrNull(3_000) {
    repository.load()
}
```

`withTimeoutOrNull` returns null on timeout. Be careful: null may also
be a legitimate domain value, so model timeout distinctly if the
distinction matters.

## 7.5 NonCancellable

Use `withContext(NonCancellable)` sparingly for cleanup that must finish
after cancellation, such as releasing a resource.

``` kotlin
try {
    doWork()
} finally {
    withContext(NonCancellable) {
        closeResource()
    }
}
```

Never use it to make the main operation ignore cancellation
indefinitely.

------------------------------------------------------------------------

# 8. Exception handling

Exception propagation depends on the builder and parent-child
relationship.

## 8.1 try/catch around suspending calls

``` kotlin
viewModelScope.launch {
    try {
        val user = repository.getUser()
        _state.value = UiState.Success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        _state.value = UiState.Error("Network unavailable")
    } catch (e: Exception) {
        _state.value = UiState.Error("Something went wrong")
    }
}
```

Prefer mapping technical exceptions into domain errors in the repository
or use case, and map domain results into UI state in the ViewModel.

## 8.2 CoroutineExceptionHandler

A `CoroutineExceptionHandler` is a last-resort handler for uncaught
exceptions in certain root coroutines, especially `launch`.

``` kotlin
val handler = CoroutineExceptionHandler { _, throwable ->
    logger.error("Uncaught coroutine exception", throwable)
}

scope.launch(handler) {
    performTask()
}
```

It is **not** a replacement for `try/catch`, and it does not handle
exceptions from `async` at the point they occur. An `async` failure is
stored in its `Deferred` and is rethrown by `await()`.

## 8.3 launch versus async failure

-   `launch`: an uncaught child failure is reported through structured
    concurrency and may cancel its parent.
-   `async`: failure is retained in the `Deferred`; calling `await()`
    observes/rethrows it. In a regular parent Job hierarchy, the child
    failure can still cancel the parent.

Do not assume that using `async` automatically isolates failures. Use
`supervisorScope` or `SupervisorJob` when isolation is intended.

## 8.4 Result type versus exceptions

For expected business outcomes, an explicit result type can make the
contract clear.

``` kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val cause: Throwable) : AppResult<Nothing>
}

suspend fun login(): AppResult<User> =
    try {
        AppResult.Success(api.login())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        AppResult.Failure(e)
    }
```

Avoid converting every `Throwable` into a generic failure. Fatal errors
and cancellation should not be treated as ordinary application failures.

------------------------------------------------------------------------

# 9. async, await, and parallel work

Use concurrency only when tasks are independent and the latency benefit
is worth the complexity.

## 9.1 Sequential execution

``` kotlin
suspend fun dashboard(): Dashboard {
    val profile = repository.profile()
    val orders = repository.orders()
    val offers = repository.offers()

    return Dashboard(profile, orders, offers)
}
```

If each call takes 300 ms, total latency can approach 900 ms.

## 9.2 Parallel execution with async

``` kotlin
suspend fun dashboard(): Dashboard = coroutineScope {
    val profile = async { repository.profile() }
    val orders = async { repository.orders() }
    val offers = async { repository.offers() }

    Dashboard(
        profile = profile.await(),
        orders = orders.await(),
        offers = offers.await()
    )
}
```

Independent calls overlap, so total latency can approach the slowest
call rather than the sum. Real latency depends on network, server,
connection-pool, and device constraints.

## 9.3 Parallelism is not always better

Avoid parallel calls when:

-   The second request depends on the first response.
-   The backend rate-limits aggressively.
-   Requests compete for a constrained resource.
-   The result must be committed in a particular order.
-   The extra resource usage outweighs latency improvements.

For many tasks, consider bounded concurrency rather than launching
thousands of requests at once.

## 9.4 Handling independent failures

``` kotlin
suspend fun loadHome(): HomeData = supervisorScope {
    val profile = async {
        runCatching { repository.profile() }
    }
    val offers = async {
        runCatching { repository.offers() }
    }

    HomeData(
        profile = profile.await().getOrNull(),
        offers = offers.await().getOrNull()
    )
}
```

This example allows one section to load if the other fails. In
production, preserve useful error information instead of silently
dropping it.

------------------------------------------------------------------------

# 10. CoroutineScope and lifecycle-aware scopes

A `CoroutineScope` combines a context and defines the lifetime of work
launched from it.

## 10.1 viewModelScope

Provided by AndroidX Lifecycle. It is cancelled when the ViewModel is
cleared.

``` kotlin
class DetailsViewModel(
    private val repository: DetailsRepository
) : ViewModel() {

    private val _state = MutableStateFlow<DetailsUiState>(DetailsUiState.Loading)
    val state: StateFlow<DetailsUiState> = _state.asStateFlow()

    fun load(id: String) {
        viewModelScope.launch {
            _state.value = DetailsUiState.Loading
            _state.value = try {
                DetailsUiState.Success(repository.getDetails(id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DetailsUiState.Error
            }
        }
    }
}
```

Use it for screen/business presentation work that should survive
configuration changes while the ViewModel survives, but should stop when
the ViewModel is cleared.

## 10.2 lifecycleScope

`lifecycleScope` is tied to a LifecycleOwner and is cancelled when that
lifecycle is destroyed.

``` kotlin
lifecycleScope.launch {
    // Work is tied to this LifecycleOwner.
}
```

For UI collection, use lifecycle-aware collection rather than collecting
continuously while the screen is stopped.

## 10.3 repeatOnLifecycle

``` kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.state.collect { state ->
            render(state)
        }
    }
}
```

The block starts when the lifecycle reaches STARTED and is cancelled
when it falls below STARTED. It starts again when the lifecycle returns
to STARTED.

For multiple flows, launch separate child collectors inside the repeat
block:

``` kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch {
            viewModel.state.collect(::render)
        }
        launch {
            viewModel.effects.collect(::handleEffect)
        }
    }
}
```

Calling `collect` sequentially on a never-ending Flow means later
collectors may never start.

## 10.4 GlobalScope

`GlobalScope` has no meaningful application feature lifecycle. Work
launched there is detached and difficult to cancel or test.

Avoid it in application code. If work must outlive a screen, give it an
explicitly owned scope or use WorkManager for persistent deferrable
work.

## 10.5 Custom application scope

An application scope can be appropriate for process-wide work, but
ownership and failure policy must be explicit.

``` kotlin
@Singleton
class AppCoroutineScope @Inject constructor() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
```

Do not use this for work that must survive process death. An in-memory
scope dies with the process.

------------------------------------------------------------------------

# 11. Flow fundamentals

`Flow<T>` represents an asynchronous stream of values.

``` kotlin
fun numbers(): Flow<Int> = flow {
    emit(1)
    emit(2)
    emit(3)
}
```

Collect it from a coroutine:

``` kotlin
viewModelScope.launch {
    numbers().collect { value ->
        println(value)
    }
}
```

## 11.1 Flow is usually cold

A normal `flow {}` is cold: its producer code runs separately for each
collector.

``` kotlin
val stream = flow {
    println("Started")
    emit(repository.load())
}

stream.collect { }
stream.collect { } // Producer runs again
```

This is useful for request-per-collection or independently executed
pipelines, but may be wrong if the source should be shared.

## 11.2 Flow is sequential by default

Operators execute sequentially unless concurrency is introduced through
operators such as `buffer`, `flatMapMerge`, or `channelFlow`.

``` kotlin
flow {
    emit(1)
    emit(2)
}.map { value ->
    value * 2
}.collect { result ->
    println(result)
}
```

## 11.3 Flow builder and emit

``` kotlin
fun observeMessages(): Flow<List<Message>> = flow {
    while (true) {
        emit(api.getMessages())
        delay(5_000)
    }
}
```

This is a simple polling flow. In a real application, prefer push-based
updates or a database-backed observable stream when available. Ensure
cancellation is respected.

## 11.4 flowOn

`flowOn` changes the context of the upstream flow operators, not the
downstream collector.

``` kotlin
repository.observeRecords()
    .map { records -> expensiveTransform(records) }
    .flowOn(Dispatchers.Default)
    .collect { uiState.value = it }
```

The collector remains in its collecting context (often Main). Do not put
`flowOn(Dispatchers.Main)` at the end simply to update UI.

## 11.5 catch

`catch` handles upstream exceptions and does not catch downstream
collector exceptions.

``` kotlin
repository.observe()
    .catch { throwable ->
        emit(emptyList())
    }
    .collect { items ->
        render(items)
    }
```

Cancellation should normally be allowed to propagate. Flow's `catch`
operator is designed to be transparent to cancellation exceptions.

## 11.6 onStart, onEach, onCompletion

``` kotlin
flow
    .onStart { showLoading() }
    .onEach { logEmission(it) }
    .onCompletion { cause ->
        hideLoading()
        logCompletion(cause)
    }
    .collect(::render)
```

-   `onStart`: runs before upstream collection begins.
-   `onEach`: performs an action for each emission.
-   `onCompletion`: runs on normal completion, failure, or cancellation;
    inspect the cause.

------------------------------------------------------------------------

# 12. StateFlow and SharedFlow

Both are hot flows, but their semantics differ.

## 12.1 StateFlow

`StateFlow` represents the latest state.

Properties:

-   Always has an initial value.
-   Has a current `value`.
-   Replays the latest value to a new collector.
-   Conflates updates; slow collectors may skip intermediate values.
-   Uses equality-based conflation.
-   Does not complete normally.

``` kotlin
private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
val uiState: StateFlow<UiState> = _uiState.asStateFlow()

fun refresh() {
    viewModelScope.launch {
        _uiState.value = UiState.Loading
        val result = repository.load()
        _uiState.value = UiState.Success(result)
    }
}
```

Prefer immutable state objects and expose `StateFlow`, not
`MutableStateFlow`.

### update

For atomic state updates:

``` kotlin
_uiState.update { current ->
    current.copy(isRefreshing = true)
}
```

Avoid read-modify-write sequences from multiple coroutines without
atomic update or synchronization.

## 12.2 SharedFlow

`SharedFlow` broadcasts values to multiple collectors. It can be
configured with replay and buffer capacity.

``` kotlin
private val _events = MutableSharedFlow<UiEvent>()
val events = _events.asSharedFlow()

suspend fun sendEvent(event: UiEvent) {
    _events.emit(event)
}
```

Key configuration:

-   `replay`: number of recent values replayed to new subscribers.
-   `extraBufferCapacity`: extra values buffered beyond replay.
-   `onBufferOverflow`: behavior when buffer is full.

### StateFlow versus SharedFlow

  Feature                 StateFlow                  SharedFlow
  ----------------------- -------------------------- --------------------------------
  Represents              Current state              Broadcast stream
  Initial value           Required                   Not required
  Latest value property   Yes                        No
  New collector           Gets current state         Gets replay cache
  Equality conflation     Yes                        No equivalent state conflation
  Completion              Never completes normally   Never completes normally
  Typical use             Screen state               Broadcast events / signals

### Events are not always guaranteed

A default `MutableSharedFlow()` with no replay and no extra buffer does
not retain values when there are no subscribers. An emission made
without subscribers can be lost.

For UI effects, choose semantics deliberately. If an event must survive
collector absence or process recreation, model it as state or persist
it; do not assume SharedFlow is a durable event queue.

## 12.3 State versus one-time effects

Good state examples:

-   Loading indicator.
-   Loaded list.
-   Selected tab.
-   Validation errors currently shown.
-   Whether a dialog is visible.

Possible one-time effects:

-   Navigate to a destination.
-   Show a transient message.
-   Launch an external activity.

A navigation event can be lost or repeated depending on lifecycle and
replay behavior. Design the consumer and acknowledgement semantics
carefully.

------------------------------------------------------------------------

# 13. Flow operators

## 13.1 Transformation

``` kotlin
flow.map { it.name }
flow.mapNotNull { it.optionalValue }
flow.transform { value ->
    emit(value)
    emit(value * 2)
}
```

## 13.2 Filtering

``` kotlin
flow.filter { it.isActive }
flow.filterNotNull()
flow.distinctUntilChanged()
flow.take(5)
flow.drop(2)
```

`distinctUntilChanged()` suppresses consecutive equal values. Applying
it to a StateFlow is generally redundant because StateFlow already
conflates equal values.

## 13.3 Combining flows

### combine

Emits using the latest value from each input after each has emitted at
least once.

``` kotlin
combine(userFlow, settingsFlow) { user, settings ->
    ProfileUiState(user, settings)
}
```

Use it when the output depends on the latest state from multiple
sources.

### zip

Pairs values by emission position: first with first, second with second.

``` kotlin
flowA.zip(flowB) { a, b ->
    Pair(a, b)
}
```

Use it when positional pairing is intended. It is not the same as
combining latest state.

## 13.4 flatMapLatest

Cancels the previous inner flow when a new upstream value arrives.

``` kotlin
queryFlow
    .debounce(300)
    .distinctUntilChanged()
    .flatMapLatest { query ->
        repository.search(query)
    }
```

Excellent for search-as-you-type: stale search work is cancelled when a
newer query arrives.

## 13.5 flatMapConcat and flatMapMerge

-   `flatMapConcat`: collects inner flows sequentially.
-   `flatMapMerge`: collects multiple inner flows concurrently, with a
    configurable concurrency limit.
-   `flatMapLatest`: keeps the latest inner flow and cancels the
    previous one.

## 13.6 debounce and sample

-   `debounce`: emits a value only after no newer value arrives for the
    specified duration.
-   `sample`: periodically emits the latest value observed during the
    sampling interval.

Search fields commonly use `debounce`. UI telemetry or rapidly changing
signals may use `sample`.

## 13.7 buffer and conflate

-   `buffer`: allows upstream and downstream to run concurrently using a
    channel buffer.
-   `conflate`: lets a slow collector skip intermediate values and
    receive the latest available value.

Use them only when the semantics permit skipped or queued values.

## 13.8 collectLatest

Cancels the previous collector action when a new value arrives.

``` kotlin
queryFlow.collectLatest { query ->
    val results = repository.search(query)
    render(results)
}
```

Use it when processing an older value is no longer useful. The action
must be cancellable for cancellation to take effect promptly.

------------------------------------------------------------------------

# 14. Cold flows, hot flows, and channelFlow

## 14.1 shareIn

Converts a cold flow into a hot SharedFlow within a supplied scope.

``` kotlin
val sharedUpdates = repository.observeUpdates()
    .shareIn(
        scope = applicationScope,
        started = SharingStarted.WhileSubscribed(5_000),
        replay = 1
    )
```

Common start policies:

-   `Eagerly`: starts immediately and remains active for the scope
    lifetime.
-   `Lazily`: starts when the first subscriber appears and stays active.
-   `WhileSubscribed`: starts with subscribers and can stop after a
    timeout.

## 14.2 stateIn

Converts a Flow into StateFlow.

``` kotlin
val uiState: StateFlow<UiState> = repository.observeItems()
    .map<List<Item>, UiState> { UiState.Success(it) }
    .catch { emit(UiState.Error) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )
```

Use it when multiple UI consumers need a shared state stream or when a
Flow should be exposed as StateFlow.

## 14.3 channelFlow

`channelFlow` supports safely sending values from multiple coroutines or
contexts into one Flow.

``` kotlin
fun observeCombined(): Flow<Event> = channelFlow {
    launch {
        sourceA.collect { send(Event.FromA(it)) }
    }

    launch {
        sourceB.collect { send(Event.FromB(it)) }
    }
}
```

The channelFlow block completes when its block and children complete. It
is useful for concurrent producers; do not use it when a simple
`combine` expresses the requirement more clearly.

------------------------------------------------------------------------

# 15. Channels and select

A Channel is a coroutine communication primitive. It is conceptually
similar to a suspending queue.

``` kotlin
val channel = Channel<String>(capacity = Channel.BUFFERED)

launch {
    channel.send("Hello")
}

launch {
    val message = channel.receive()
}
```

## 15.1 Channel capacities

-   `RENDEZVOUS` / capacity `0`: sender and receiver rendezvous.
-   `CONFLATED`: retains only the latest value.
-   `BUFFERED`: uses a default buffer.
-   `UNLIMITED`: unbounded queue; can grow and consume memory.

Avoid unlimited channels unless growth is bounded by design.

## 15.2 Closing a channel

``` kotlin
channel.close()
```

Closing indicates no more values will be sent. Existing buffered values
can still be received. Cancellation is different: it cancels the channel
and its operations.

## 15.3 Channel versus Flow

  -----------------------------------------------------------------------
  Channel                             Flow
  ----------------------------------- -----------------------------------
  Communication primitive             Stream abstraction

  Can be hot                          Flow can be cold or hot

  Sends and receives                  Emits and collects

  Supports backpressure through       Operators define stream behavior
  suspending send                     

  Often single-consumer queue         Supports multiple collectors
  semantics                           depending on implementation
  -----------------------------------------------------------------------

Prefer Flow for data streams and repository observation. Use Channel for
explicit coroutine-to-coroutine communication when queue semantics are
needed.

## 15.4 select

`select` waits for the first of multiple suspending clauses to become
available.

``` kotlin
val result = select<String> {
    channelA.onReceive { "A: $it" }
    channelB.onReceive { "B: $it" }
}
```

It is a specialized concurrency tool. Be aware of resource cleanup and
the behavior of losing clauses.

------------------------------------------------------------------------

# 16. Concurrency, synchronization, and shared state

Coroutines can run concurrently. Shared mutable state still requires
protection.

## 16.1 Race condition

``` kotlin
var counter = 0

coroutineScope {
    repeat(1_000) {
        launch(Dispatchers.Default) {
            counter++ // Race condition
        }
    }
}
```

Multiple coroutines can read the same old value and overwrite one
another.

## 16.2 Mutex

A Mutex provides coroutine-friendly mutual exclusion.

``` kotlin
private val mutex = Mutex()
private var counter = 0

suspend fun increment() {
    mutex.withLock {
        counter++
    }
}
```

`withLock` suspends while waiting; it does not block a thread like a
traditional synchronized monitor.

## 16.3 Atomic types

For simple counters:

``` kotlin
private val counter = AtomicInteger(0)

fun increment() {
    counter.incrementAndGet()
}
```

Atomic types are useful for individual atomic operations, not complex
multi-field invariants.

## 16.4 Thread confinement

Confine mutable state to one dispatcher/thread when appropriate.

``` kotlin
withContext(Dispatchers.Main) {
    // Main-thread-confined UI state mutation
}
```

Thread confinement can simplify correctness, but do not move expensive
computation to Main.

## 16.5 Actor-style state ownership

A single coroutine can own mutable state and receive commands through a
Channel. This can avoid multiple writers, though it introduces queueing
and lifecycle concerns. For ordinary UI state, a ViewModel with atomic
StateFlow updates is often simpler.

------------------------------------------------------------------------

# 17. Android architecture patterns

## 17.1 Recommended responsibility split

-   UI: renders state and sends user actions.
-   ViewModel: coordinates screen state and user actions.
-   Use case: contains reusable business orchestration when useful.
-   Repository: abstracts data sources and maps data/domain models.
-   Data source: communicates with API, Room, DataStore, files, etc.

Do not create layers only for ceremony. Keep ownership and test
boundaries clear.

## 17.2 Repository with suspend and Flow

``` kotlin
interface ProductRepository {
    fun observeProducts(): Flow<List<Product>>
    suspend fun refreshProducts()
    suspend fun getProduct(id: String): Product?
}
```

A common offline-first approach is to observe Room as the source of
truth and refresh the database from the network.

``` kotlin
class OfflineFirstProductRepository(
    private val dao: ProductDao,
    private val api: ProductApi,
    private val ioDispatcher: CoroutineDispatcher
) : ProductRepository {

    override fun observeProducts(): Flow<List<Product>> =
        dao.observeProducts().map { rows -> rows.map(::toDomain) }

    override suspend fun refreshProducts() {
        val response = api.getProducts()
        withContext(ioDispatcher) {
            dao.upsertAll(response.map(::toEntity))
        }
    }

    override suspend fun getProduct(id: String): Product? =
        dao.getProduct(id)?.let(::toDomain)
}
```

If the DAO suspend method is already managed by Room, an additional
dispatcher switch may not be required. The example makes the blocking
boundary explicit only where necessary.

## 17.3 MVI-style ViewModel

``` kotlin
data class ProductsUiState(
    val isLoading: Boolean = false,
    val products: List<Product> = emptyList(),
    val errorMessage: String? = null
)

sealed interface ProductsAction {
    data object Refresh : ProductsAction
}

class ProductsViewModel(
    private val repository: ProductRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProductsUiState())
    val state = _state.asStateFlow()

    fun onAction(action: ProductsAction) {
        when (action) {
            ProductsAction.Refresh -> refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                repository.refreshProducts()
                _state.update { it.copy(isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _state.update {
                    it.copy(isLoading = false, errorMessage = "Network error")
                }
            }
        }
    }
}
```

In an offline-first implementation, the observed database Flow may
update the product list independently of the refresh call. Avoid
duplicating state unnecessarily.

## 17.4 Avoid duplicate requests

Potential strategies:

-   Keep one in-flight Job and cancel/replace it when appropriate.
-   Use `flatMapLatest` for query-driven work.
-   Share a source with `stateIn` or `shareIn`.
-   Deduplicate requests in a repository when multiple screens need the
    same data.
-   Use a cache or database as the source of truth.
-   Make server mutations idempotent where possible.

The correct strategy depends on whether the request is replaceable,
shareable, or must complete.

------------------------------------------------------------------------

# 18. Jetpack Compose integration

## 18.1 LaunchedEffect

Starts a coroutine tied to a composable's presence and keys. It is
cancelled when the composable leaves composition or its keys change.

``` kotlin
@Composable
fun ProductScreen(productId: String, viewModel: ProductViewModel) {
    LaunchedEffect(productId) {
        viewModel.load(productId)
    }
}
```

Use it for composition-scoped side effects. Do not launch network work
directly in the composable body.

## 18.2 rememberCoroutineScope

Provides a scope tied to the composable's lifecycle in composition.
Useful for event handlers such as a snackbar or drawer action.

``` kotlin
@Composable
fun SaveButton(snackbarHostState: SnackbarHostState) {
    val scope = rememberCoroutineScope()

    Button(
        onClick = {
            scope.launch {
                snackbarHostState.showSnackbar("Saved")
            }
        }
    ) {
        Text("Save")
    }
}
```

Do not use it for work that should outlive the composable.

## 18.3 collectAsStateWithLifecycle

Preferred for collecting UI state in Android Compose:

``` kotlin
@Composable
fun ProductRoute(viewModel: ProductViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ProductScreen(
        state = state,
        onRefresh = viewModel::refresh
    )
}
```

This collects in a lifecycle-aware way. Add the Lifecycle Compose
dependency compatible with the project's version catalog.

## 18.4 LaunchedEffect versus rememberCoroutineScope

  -----------------------------------------------------------------------
  LaunchedEffect                      rememberCoroutineScope
  ----------------------------------- -----------------------------------
  Starts automatically when entering  Returns a scope for later use
  composition                         

  Restarts when keys change           Does not restart based on keys

  Good for reacting to state/keys     Good for launching from callbacks

  Cancelled when leaving composition  Scope cancelled when leaving
                                      composition
  -----------------------------------------------------------------------

## 18.5 DisposableEffect

Use for registering and unregistering non-coroutine listeners or
callbacks. It is not a coroutine builder.

## 18.6 SideEffect

Runs after successful recomposition to publish Compose state to
non-Compose code. It should be short and non-blocking.

## 18.7 Avoid effect misuse

-   Do not call `launch` directly in the composable body.
-   Do not use `LaunchedEffect(Unit)` as a universal replacement for
    ViewModel event handling.
-   Choose keys carefully; changing keys cancels and restarts the
    effect.
-   Do not put stable business operations in a scope that disappears
    when a small composable leaves composition.

------------------------------------------------------------------------

# 19. WorkManager and long-running work

Coroutines and WorkManager solve different lifecycle problems.

  -----------------------------------------------------------------------
  Coroutine scope                     WorkManager
  ----------------------------------- -----------------------------------
  In-memory execution                 Persistent scheduled work

  Cancelled with owning scope/process Work can be rescheduled after
                                      process death

  Good for screen and app-session     Good for deferrable, guaranteed
  work                                work

  Immediate coordination              Constraints, retries, backoff,
                                      unique work
  -----------------------------------------------------------------------

Use WorkManager for tasks such as:

-   Uploading pending documents.
-   Syncing queued changes.
-   Retrying work after network recovery.
-   Periodic maintenance.
-   Deferrable background processing.

A `CoroutineWorker` lets you implement a worker with suspending code:

``` kotlin
class UploadWorker(
    appContext: Context,
    params: WorkerParameters,
    private val repository: UploadRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            repository.uploadPendingDocuments()
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
```

Use unique work to prevent duplicate jobs where required. Respect
WorkManager constraints and execution limits; do not treat it as an
unrestricted background service.

------------------------------------------------------------------------

# 20. Coroutine testing

Use `kotlinx-coroutines-test`. The test library provides virtual time
and deterministic control over coroutine scheduling.

## 20.1 Dependencies

Use versions aligned with the Kotlin/coroutines versions in your
project.

``` kotlin
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:<version>")
testImplementation("app.cash.turbine:turbine:<version>") // Optional Flow testing
```

## 20.2 runTest

``` kotlin
@Test
fun loadData_returnsExpectedValue() = runTest {
    val result = repository.load()
    assertEquals(expected, result)
}
```

`runTest` uses a test scheduler and skips delays scheduled on that
scheduler when advancing virtual time.

## 20.3 StandardTestDispatcher

Queues coroutine work until the test scheduler is advanced or yielded.

``` kotlin
@Test
fun example() = runTest {
    val dispatcher = StandardTestDispatcher(testScheduler)

    val job = launch(dispatcher) {
        delay(1_000)
    }

    runCurrent()
    advanceTimeBy(1_000)
    advanceUntilIdle()

    job.join()
}
```

## 20.4 UnconfinedTestDispatcher

Starts coroutines eagerly until their first suspension. It can make
simple tests convenient, but does not model all scheduling behavior.
Prefer StandardTestDispatcher when you need precise control.

## 20.5 Main dispatcher rule

ViewModels commonly use `viewModelScope`, which uses Main. Replace Main
with a test dispatcher in unit tests.

``` kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
```

Use the same scheduler for test dispatchers so virtual time is
coordinated.

## 20.6 Testing ViewModel state

``` kotlin
@Test
fun refresh_emitsLoadedState() = runTest {
    val repository = FakeProductRepository()
    val viewModel = ProductViewModel(repository)

    viewModel.refresh()

    advanceUntilIdle()

    assertEquals(
        expectedProducts,
        viewModel.state.value.products
    )
}
```

A fake repository is often clearer than mocking a complex Flow or
coroutine behavior.

## 20.7 Testing Flow with Turbine

``` kotlin
@Test
fun stateFlow_emitsValues() = runTest {
    val flow = flowOf(1, 2, 3)

    flow.test {
        assertEquals(1, awaitItem())
        assertEquals(2, awaitItem())
        assertEquals(3, awaitItem())
        awaitComplete()
    }
}
```

For StateFlow, remember that a collector receives the current initial
value. Account for that in assertions.

## 20.8 Virtual time

-   `runCurrent()`: runs tasks scheduled at the current virtual time.
-   `advanceTimeBy(ms)`: advances virtual time.
-   `advanceUntilIdle()`: runs scheduled tasks until the scheduler is
    idle.

Avoid real `delay()` waits in unit tests. They make tests slow and
flaky.

## 20.9 Mocking suspend functions

With MockK, suspend functions can be stubbed and verified from coroutine
tests:

``` kotlin
coEvery { repository.loadProducts() } returns expectedProducts

// Execute the ViewModel action and advance the test scheduler.

coVerify(exactly = 1) {
    repository.loadProducts()
}
```

Do not over-mock flows when a small fake implementation is easier to
reason about.

------------------------------------------------------------------------

# 21. Debugging, performance, and common mistakes

## 21.1 Enable coroutine debug support

For JVM tests or local debugging, coroutine debug facilities can help
identify coroutine names and creation points. Android Studio's coroutine
debugger can show coroutine state and stack information when supported
by the project/runtime.

Give important coroutines names:

``` kotlin
viewModelScope.launch(CoroutineName("RefreshProducts")) {
    repository.refreshProducts()
}
```

## 21.2 Common mistakes

### Mistake 1: Blocking the main thread

``` kotlin
runBlocking {
    api.load()
}
```

Do not do this from UI code.

### Mistake 2: Assuming suspend means background

A suspending function can execute on Main. Move blocking or CPU-heavy
work deliberately.

### Mistake 3: Swallowing cancellation

Do not convert `CancellationException` into a normal error or fallback.

### Mistake 4: Using GlobalScope

Detached work has unclear ownership, poor testability, and can outlive
the screen unexpectedly.

### Mistake 5: Launching a coroutine for every tiny operation

Unnecessary coroutine nesting adds complexity. Use suspending functions
to compose work; create new coroutines only when independent concurrent
work or a lifecycle boundary is needed.

### Mistake 6: Collecting a Flow multiple times accidentally

A cold Flow runs once per collector. Use `shareIn` or `stateIn` when
sharing is actually required.

### Mistake 7: Using SharedFlow as a durable event queue

Default SharedFlow does not retain emissions when there are no
subscribers. Define replay/buffering or represent durable information as
state.

### Mistake 8: Updating shared mutable state without synchronization

Use immutable state, `StateFlow.update`, Mutex, atomic types, or
confinement.

### Mistake 9: Catching Throwable broadly

Do not suppress cancellation or fatal errors. Catch expected exception
types.

### Mistake 10: Unbounded concurrency

Launching a coroutine per item for a huge collection can overload
memory, the server, or connection pools. Bound concurrency.

## 21.3 Performance checklist

-   Keep main-thread work short.
-   Profile before moving code between dispatchers.
-   Use Default for CPU-heavy transformations.
-   Use IO for blocking I/O.
-   Avoid unnecessary context switches.
-   Cancel stale work.
-   Debounce high-frequency input.
-   Share expensive upstream streams when appropriate.
-   Bound concurrent requests.
-   Avoid unbounded channel buffers.
-   Test cancellation and failure paths.
-   Measure end-to-end latency, not just coroutine execution time.

------------------------------------------------------------------------

# 22. Senior-level design scenarios

## Scenario A: Search-as-you-type

**Requirement:** Search API should not call the server for every
keystroke. Old requests must not overwrite new results.

``` kotlin
class SearchViewModel(
    private val repository: SearchRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    val results: StateFlow<SearchUiState> = query
        .debounce(300)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { value ->
            if (value.isBlank()) {
                flowOf(SearchUiState.Empty)
            } else {
                repository.search(value)
                    .map<SearchResult, SearchUiState> {
                        SearchUiState.Success(it)
                    }
                    .onStart { emit(SearchUiState.Loading) }
                    .catch { emit(SearchUiState.Error) }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SearchUiState.Empty
        )

    fun onQueryChanged(value: String) {
        query.value = value
    }
}
```

**Interview explanation:**

-   StateFlow stores the latest query.
-   Debounce waits for typing to pause.
-   `distinctUntilChanged` avoids duplicate requests.
-   `flatMapLatest` cancels the previous search pipeline.
-   `stateIn` shares the result as screen state.
-   Lifecycle-aware collection stops unnecessary UI collection.

## Scenario B: Screen loads three independent APIs

Use `coroutineScope` plus `async` when all three results are required.
Use `supervisorScope` and per-section error states when sections can
fail independently.

Discuss API rate limits, partial rendering, timeouts, retry policy, and
cancellation when the screen is no longer relevant.

## Scenario C: Rotation during a request

A ViewModel survives configuration changes, so a request launched in
`viewModelScope` can continue across rotation. The new
Activity/Composable observes the same ViewModel state.

Do not launch the same initial request on every recomposition. Use a
deliberate initial-load policy, stable state, or idempotent refresh
operation.

## Scenario D: User leaves a screen during upload

Ask whether the upload should stop:

-   If it is screen-only work, use `viewModelScope` and allow
    cancellation.
-   If it must continue reliably, enqueue it with WorkManager and
    persist upload metadata.
-   If the user explicitly cancels it, propagate cancellation to the
    worker or upload operation.

## Scenario E: Multiple collectors trigger duplicate network requests

A cold flow may execute its producer for every collector. Consider a
shared upstream Flow with `stateIn`/`shareIn`, or use a database source
of truth. Pick a sharing scope and `SharingStarted` policy based on
ownership and desired lifetime.

## Scenario F: Prevent two simultaneous refresh operations

Possible approaches:

``` kotlin
private var refreshJob: Job? = null

fun refresh() {
    refreshJob?.cancel()
    refreshJob = viewModelScope.launch {
        repository.refresh()
    }
}
```

This is a replace-previous policy. If the requirement is to ignore
duplicate taps, check `refreshJob?.isActive`. If refresh calls should be
shared across consumers, coordinate at repository level. State the
desired semantics before choosing the implementation.

------------------------------------------------------------------------

# 23. Interview questions and model answers

## Fundamentals

**1. What is a coroutine?**\
A lightweight, cooperatively scheduled unit of work that can suspend
without blocking its executing thread.

**2. Is a coroutine a thread?**\
No. A coroutine is scheduled onto threads by a dispatcher. It can
suspend and resume later, potentially on another thread.

**3. What is a suspending function?**\
A function that can suspend its coroutine and resume later. It does not
automatically switch threads or create a coroutine.

**4. Does suspend mean background?**\
No. The caller's context determines where code runs unless the function
changes context.

**5. Difference between delay and Thread.sleep?**\
`delay` suspends a coroutine and releases the thread. `Thread.sleep`
blocks the current thread.

## Builders and context

**6. launch versus async?**\
`launch` returns a Job and is used for work without a direct result.
`async` returns Deferred and provides a result through `await`.

**7. async versus withContext?**\
Use `async` for concurrent work that produces a Deferred result. Use
`withContext` to execute a block in another context and return its
result while preserving structured execution.

**8. What does Dispatchers.IO do?**\
It is designed for blocking I/O work. It does not make an API
non-blocking by itself.

**9. Default versus IO?**\
Default is intended for CPU-intensive work; IO is intended for blocking
I/O.

**10. What is CoroutineContext?**\
A set of elements such as Job, dispatcher, name, and exception handler
that define coroutine behavior.

## Structured concurrency and cancellation

**11. What is structured concurrency?**\
Child work is scoped to a parent. Parent completion waits for children,
and cancellation propagates through the hierarchy.

**12. coroutineScope versus supervisorScope?**\
In coroutineScope, a child failure normally cancels the scope and
siblings. In supervisorScope, a child failure does not automatically
cancel siblings.

**13. Is cancellation immediate?**\
Cancellation is cooperative. It is observed at cancellable suspension
points or explicit checks such as `ensureActive`.

**14. Why rethrow CancellationException?**\
Because cancellation is a control signal, not an ordinary application
failure. Swallowing it can leave obsolete work running.

**15. withTimeout versus withTimeoutOrNull?**\
The former throws a timeout cancellation exception; the latter returns
null on timeout.

## Flow

**16. Flow versus suspend function?**\
A suspend function usually returns one result. Flow represents a stream
of zero, one, or many values over time.

**17. Cold versus hot Flow?**\
A cold Flow starts its producer for each collector. A hot Flow exists
independently of a particular collector and can broadcast values.

**18. StateFlow versus SharedFlow?**\
StateFlow represents current state and requires an initial value.
SharedFlow broadcasts values and supports configurable replay and
buffering.

**19. combine versus zip?**\
`combine` uses the latest value from each source. `zip` pairs emissions
by position.

**20. flatMapLatest versus flatMapMerge?**\
`flatMapLatest` cancels the previous inner flow when a new value
arrives. `flatMapMerge` collects multiple inner flows concurrently.

**21. flowOn versus withContext?**\
`flowOn` changes the context of upstream Flow operators. `withContext`
changes context for a suspending block.

**22. collect versus collectLatest?**\
`collect` processes each emission in sequence. `collectLatest` cancels
the previous action when a new value arrives.

**23. buffer versus conflate?**\
`buffer` allows producer and consumer to run with queued values.
`conflate` allows intermediate values to be skipped in favor of the
latest.

## Android

**24. What is viewModelScope?**\
A lifecycle-aware scope cancelled when its ViewModel is cleared.

**25. lifecycleScope versus viewModelScope?**\
`lifecycleScope` is tied to a LifecycleOwner. `viewModelScope` is tied
to a ViewModel and survives Activity recreation when the ViewModel is
retained.

**26. Why use repeatOnLifecycle?**\
It starts collection while the lifecycle is at least the target state
and cancels it when the lifecycle falls below that state.

**27. LaunchedEffect versus rememberCoroutineScope?**\
LaunchedEffect starts work based on composition and keys.
rememberCoroutineScope provides a scope to launch work from callbacks.

**28. Coroutine versus WorkManager?**\
A coroutine is in-memory scoped work. WorkManager persists scheduling
information and is suited to deferrable work that should survive process
death.

## Testing and production

**29. Why use runTest?**\
It provides deterministic coroutine testing and virtual time, allowing
delays to be advanced without waiting in real time.

**30. How do you test StateFlow?**\
Collect it with a test collector or assert its value after advancing the
test scheduler. Account for the initial value.

**31. How do you avoid duplicate API calls?**\
Use deliberate ownership, sharing, request deduplication,
cancellation/replacement, or a database source of truth depending on the
requirement.

**32. How do you prevent race conditions?**\
Use immutable state, atomic updates, Mutex, atomic types, or thread
confinement.

**33. How do you debug a stuck coroutine?**\
Inspect coroutine jobs and stack traces, identify suspension points and
parent jobs, check whether cancellation was propagated, and use
coroutine debugging tools.

**34. How do you handle partial screen failures?**\
Model each section's loading/success/error state independently and use
supervisor-style isolation when failures should not cancel sibling
tasks.

**35. What causes memory leaks with coroutines?**\
Scopes that outlive their owner, detached work, collectors that are
never cancelled, and closures retaining Activity/View references.

------------------------------------------------------------------------

# 24. Quick revision sheet

## APIs to remember

  API                   Remember
  --------------------- ---------------------------------------
  `launch`              Starts coroutine, returns Job
  `async`               Starts coroutine, returns Deferred
  `await`               Suspends for Deferred result
  `withContext`         Switch context for a block
  `coroutineScope`      Structured child scope
  `supervisorScope`     Child failures isolated from siblings
  `ensureActive`        Check cancellation
  `yield`               Cooperatively yield execution
  `withTimeout`         Timeout by cancellation exception
  `flow`                Create cold Flow
  `flowOn`              Change upstream context
  `stateIn`             Convert Flow to StateFlow
  `shareIn`             Convert Flow to SharedFlow
  `combine`             Latest values from inputs
  `zip`                 Pair emissions by position
  `flatMapLatest`       Cancel previous inner flow
  `debounce`            Wait for quiet period
  `collectLatest`       Cancel previous collector action
  `Mutex.withLock`      Coroutine-friendly mutual exclusion
  `repeatOnLifecycle`   Lifecycle-aware collection

## Rules senior Android engineers should state confidently

1.  `suspend` does not mean background execution.
2.  A coroutine is not a thread.
3.  Blocking work must be moved off Main.
4.  Use Default for CPU-heavy work and IO for blocking I/O.
5.  Prefer structured concurrency over detached scopes.
6.  Preserve cancellation; do not swallow CancellationException.
7.  Use `async` for independent concurrent results, not as a default
    replacement for launch.
8.  Use StateFlow for current UI state.
9.  Use SharedFlow only when its replay and buffering semantics match
    the event requirement.
10. Use `flatMapLatest` for replaceable work such as search.
11. Use `repeatOnLifecycle` or `collectAsStateWithLifecycle` for
    lifecycle-aware UI collection.
12. Use WorkManager for persistent deferrable work, not a screen scope.
13. Use `runTest` and a shared test scheduler for deterministic tests.
14. Bound concurrency and buffer sizes.
15. Make dispatcher choices at the layer that knows whether the work
    blocks or is CPU-intensive.

## Suggested study order

1.  Master `launch`, `async`, `withContext`, Job, and dispatchers.
2.  Practise cancellation, exception propagation, and structured
    concurrency.
3.  Master Flow operators, StateFlow, SharedFlow, and sharing policies.
4.  Implement a search screen using debounce and flatMapLatest.
5.  Implement an offline-first repository using Room Flow and network
    refresh.
6.  Implement lifecycle-aware Compose collection.
7.  Write ViewModel and Flow tests with `runTest`.
8.  Practise the senior-level scenarios and explain trade-offs aloud.

------------------------------------------------------------------------

## Official references

-   Kotlin Coroutines guide:
    https://kotlinlang.org/docs/coroutines-guide.html
-   kotlinx.coroutines API:
    https://kotlinlang.org/api/kotlinx.coroutines/
-   Android coroutines guide:
    https://developer.android.com/kotlin/coroutines
-   Android lifecycle-aware coroutines:
    https://developer.android.com/topic/libraries/architecture/coroutines
-   StateFlow and SharedFlow:
    https://developer.android.com/kotlin/flow/stateflow-and-sharedflow
-   Testing coroutines:
    https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-test/
-   WorkManager:
    https://developer.android.com/topic/libraries/architecture/workmanager

**Version note:** APIs and dependency versions evolve. Use versions
compatible with your Kotlin, Android Gradle Plugin, Lifecycle, and
kotlinx.coroutines versions. Check the official documentation when
implementing in a production project.
