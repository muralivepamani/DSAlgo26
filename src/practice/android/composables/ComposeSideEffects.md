# Side Effects in Jetpack Compose

Side effects are operations that happen outside the normal UI composition process, such as API calls, logging, navigation, showing Toasts, registering listeners, or updating external state.

Compose provides dedicated effect APIs to perform these operations safely according to the composition lifecycle.

## 1. Side-effect APIs at a glance

| API | Purpose | Execution |
|---|---|---|
| `LaunchedEffect` | Coroutine-based operations | When it enters composition; restarts when keys change |
| `rememberCoroutineScope` | Launch a coroutine from callbacks | When explicitly invoked |
| `DisposableEffect` | Register and unregister resources | On enter; cleanup on key change or disposal |
| `SideEffect` | Publish Compose state to external objects | After every successful recomposition |
| `produceState` | Convert external data into Compose State | When it enters composition; restarts when keys change |
| `derivedStateOf` | Optimize derived state calculations | When dependencies change; updates when result changes |
| `snapshotFlow` | Convert Compose State into Flow | When collected inside a coroutine |
| `rememberUpdatedState` | Read the latest value in a long-running effect | Updated during recomposition |

## 2. `LaunchedEffect`

Used to execute suspend functions inside a coroutine.

```kotlin
@Composable
fun UserScreen(userId: String) {
    LaunchedEffect(userId) {
        // Runs when entering composition and whenever userId changes.
        val user = repository.getUser(userId)
    }
}
```

**Important:**
- Starts when it enters composition.
- Restarts when a key changes.
- Cancels the previous coroutine when a key changes.
- Cancels when it leaves composition.

Common use cases:
- API calls
- Animations
- Collecting Flow
- Delayed operations

```kotlin
LaunchedEffect(Unit) {
    viewModel.uiState.collect { state ->
        // React to state updates.
    }
}
```

Use a `ViewModel` for business logic and data loading in production screens; use `LaunchedEffect` to trigger UI-related work or collect UI events when appropriate.

## 3. `rememberCoroutineScope`

Used when you want to launch a coroutine in response to user interactions.

```kotlin
@Composable
fun MyScreen() {
    val scope = rememberCoroutineScope()

    Button(
        onClick = {
            scope.launch {
                delay(1_000)
                println("Button clicked")
            }
        }
    ) {
        Text("Click")
    }
}
```

**Difference from `LaunchedEffect`:**
- `LaunchedEffect`: launches automatically when entering composition or when keys change.
- `rememberCoroutineScope`: provides a scope so you can launch manually, typically from callbacks.

The scope is cancelled when the composable call leaves composition.

## 4. `DisposableEffect`

Used when you need setup and cleanup when a composable enters or leaves composition, or when an effect key changes.

```kotlin
@Composable
fun LifecycleObserver() {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            println("Lifecycle: $event")
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
```

Common use cases:
- Registering lifecycle observers
- Adding event listeners
- Registering broadcast receivers
- Managing subscriptions

Always release the resource in `onDispose`.

## 5. `SideEffect`

Executes after every successful recomposition.

```kotlin
@Composable
fun AnalyticsScreen(analytics: Analytics) {
    SideEffect {
        analytics.setCurrentScreen("Home")
    }

    Text("Home Screen")
}
```

Important:
- Runs after every successful recomposition.
- Does not launch a coroutine.
- Does not provide automatic cleanup.
- Keep the operation quick and safe to repeat.

## 6. `produceState`

Converts external or asynchronous data into Compose State.

```kotlin
@Composable
fun UserData(userId: String): State<User?> {
    return produceState<User?>(
        initialValue = null,
        userId
    ) {
        value = repository.getUser(userId)
    }
}
```

Usage:

```kotlin
@Composable
fun UserContent() {
    val user by UserData("123")

    Text(user?.name ?: "Loading...")
}
```

Useful when adapting an external or asynchronous source into Compose State. For a `Flow`, prefer `collectAsState()` or `collectAsStateWithLifecycle()` where appropriate.

## 7. `derivedStateOf`

Used to calculate state based on other state values while avoiding unnecessary downstream recompositions when the derived result has not changed.

```kotlin
@Composable
fun ScrollScreen() {
    val listState = rememberLazyListState()

    val showButton by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0
        }
    }

    if (showButton) {
        Button(onClick = {}) {
            Text("Back to top")
        }
    }
}
```

The scroll position can change frequently, but the derived Boolean only changes when the first visible item crosses the threshold.

Use `derivedStateOf` when inputs change more frequently than the derived result. It is not necessary for every simple calculation.

## 8. `snapshotFlow`

Converts Compose snapshot state into Kotlin Flow.

```kotlin
@Composable
fun ScrollScreen() {
    val listState = rememberLazyListState()

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex
        }.collect { index ->
            println("Visible index: $index")
        }
    }
}
```

Useful for:
- Scroll analytics
- Observing Compose state using Flow operators
- Debouncing state changes
- Reacting to state changes asynchronously

`snapshotFlow` emits when the value read by its block changes; equal consecutive results are not emitted.

## 9. `rememberUpdatedState`

Useful when a long-running effect needs the latest callback without restarting the effect.

```kotlin
@Composable
fun Timer(onTimeout: () -> Unit) {
    val latestCallback by rememberUpdatedState(onTimeout)

    LaunchedEffect(Unit) {
        delay(5_000)
        latestCallback()
    }
}
```

Without `rememberUpdatedState`, the coroutine could retain an outdated callback captured when it started.

* [**LifecycleEventEffect**]()

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
fun HomeScreen() {

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        Log.d("HomeScreen", "Started")
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        Log.d("HomeScreen", "Resumed")
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        Log.d("HomeScreen", "Paused")
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        Log.d("HomeScreen", "Stopped")
    }
}

## 10. Important interview differences

| Comparison | Key difference |
|---|---|
| `LaunchedEffect` vs `rememberCoroutineScope` | Automatic launch tied to keys vs manual launch from callbacks |
| `LaunchedEffect` vs `DisposableEffect` | Coroutine work vs resource setup and cleanup |
| `SideEffect` vs `LaunchedEffect` | Synchronous post-composition operation vs coroutine |
| `produceState` vs `collectAsState` | Adapts arbitrary producer work to State vs collects a Flow as State |
| `derivedStateOf` vs `remember` | Tracks snapshot dependencies and derived changes vs caches a calculation |
| `snapshotFlow` vs `derivedStateOf` | Converts snapshot reads to Flow vs produces derived Compose State |

## 11. `LaunchedEffect` lifecycle

1. The composable enters composition.
2. `LaunchedEffect` starts its coroutine.
3. If a key changes, the old coroutine is cancelled and a new one starts.
4. If the composable leaves composition, the coroutine is cancelled.

## 12. Interview questions and answers

### 1. What happens if you use `LaunchedEffect(Unit)` and the composable recomposes 10 times?

It does not restart for ordinary recompositions. It runs once for that call's composition lifetime, unless it leaves and re-enters composition.

### 2. What happens when a `LaunchedEffect` key changes?

The existing coroutine is cancelled and a new coroutine starts with the new key.

### 3. Can `SideEffect` call suspend functions?

No. `SideEffect` is not a coroutine. Use `LaunchedEffect` for suspend operations.

### 4. When should you use `DisposableEffect` instead of `LaunchedEffect`?

Use `DisposableEffect` when setting up a resource that requires cleanup, such as a listener or lifecycle observer.

### 5. Does `rememberCoroutineScope` survive recomposition?

Yes. Its scope is remembered across recompositions and is cancelled when its composable call leaves composition.

### 6. Why use `rememberUpdatedState`?

To access the latest callback or value inside a long-running effect without restarting that effect.

## 13. Interview preparation priorities

Focus especially on:
1. `LaunchedEffect` — keys, cancellation, and lifecycle.
2. `rememberCoroutineScope` — launching work from click callbacks.
3. `DisposableEffect` — setup and cleanup.
4. `SideEffect` — when it runs and why it must be safe to repeat.
5. `rememberUpdatedState` — avoiding stale callbacks.
6. `derivedStateOf` and `snapshotFlow` — state observation and performance.

**Interview tip:** Be ready to explain not just what each API does, but when it starts, what causes it to restart, and when its work is cancelled.
