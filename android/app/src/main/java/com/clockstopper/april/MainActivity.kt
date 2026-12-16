// April UI refresh: high-visibility Anonymous artwork and account feedback.
package com.clockstopper.april

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Void = Color(0xFF080706)
private val Ember = Color(0xFFFF5A00)
private val Flame = Color(0xFFFF8A24)
private val Smoke = Color(0xFF17110E)
private val Ash = Color(0xFFB7A69B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AprilApp(AprilApi(applicationContext)) }
    }
}

@Composable
private fun AprilApp(api: AprilApi) {
    val scope = rememberCoroutineScope()
    var apiUrl by remember { mutableStateOf("https://april-api-pied.vercel.app") }
    var email by remember { mutableStateOf("nastynate2683@gmail.com") }
    var displayName by remember { mutableStateOf("Andrew") }
    var isRegistering by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var signedIn by remember { mutableStateOf(api.hasSession()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var workspaces by remember { mutableStateOf<List<Workspace>>(emptyList()) }
    var selectedWorkspace by remember { mutableStateOf<Workspace?>(null) }
    var projects by remember { mutableStateOf<List<Project>>(emptyList()) }
    var selectedProject by remember { mutableStateOf<Project?>(null) }
    var projectFiles by remember { mutableStateOf<List<ProjectFile>>(emptyList()) }
    var selectedFile by remember { mutableStateOf<ProjectFile?>(null) }
    var editorContent by remember { mutableStateOf("") }
    var newWorkspaceName by remember { mutableStateOf("") }
    var newProjectName by remember { mutableStateOf("") }
    var newFilePath by remember { mutableStateOf("main.py") }
    var runOutput by remember { mutableStateOf("") }

    fun reportError(error: Throwable) {
        message = error.message ?: "Something went wrong. Try again."
        busy = false
    }

    fun loadWorkspaces() {
        scope.launch {
            busy = true
            try {
                workspaces = api.workspaces()
                selectedWorkspace = workspaces.firstOrNull()
                projects = selectedWorkspace?.let { api.projects(it.id) } ?: emptyList()
                message = if (workspaces.isEmpty()) "Create your first workspace." else "Your cloud workspace is connected."
            } catch (error: Throwable) { reportError(error) }
            finally { busy = false }
        }
    }

    LaunchedEffect(signedIn) {
        if (signedIn) loadWorkspaces()
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Void) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.april_background),
                    contentDescription = "April Anonymous-inspired hooded mask and question-mark figure artwork",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color(0x45080706), Color(0x78080706), Color(0xC2050505))
                        )
                    )
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("ＡＰＲＩＬ", color = Flame, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Spacer(Modifier.weight(1f))
                        Text(if (signedIn) "● ONLINE" else "● ENCRYPTED NODE", color = Ember, fontSize = 9.sp, letterSpacing = 1.2.sp, fontFamily = FontFamily.Monospace)
                    }
                    if (!signedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CyberMark(Modifier.size(112.dp))
                            QuestionHeadMark(Modifier.size(112.dp))
                        }
                        Text("ANONYMOUS // WE ARE LEGION", modifier = Modifier.fillMaxWidth(),
                            color = Ember, fontSize = 10.sp, letterSpacing = 1.5.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                        Text(" // UNAUTHORIZED ACCESS DENIED // ", modifier = Modifier.fillMaxWidth(), color = Ember, fontSize = 9.sp, letterSpacing = 1.3.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontFamily = FontFamily.Monospace)
                    }
                    Text("WE DO NOT FORGIVE.\nWE DO NOT FORGET.", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp, fontFamily = FontFamily.Monospace)
                    Text("EXPECT US.", color = Ember, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontFamily = FontFamily.Monospace)
                    Text("SILENCE ABOVE ALL ELSE.", color = Flame, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, fontFamily = FontFamily.Monospace)
                    Text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━", color = Color(0xFF6E260C), fontSize = 12.sp)

                    if (!signedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { isRegistering = true; message = "" },
                                modifier = Modifier.weight(1f).height(48.dp),
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRegistering) Ember else Smoke
                                )
                            ) {
                                Text("＋ CREATE OWNER", color = if (isRegistering) Color.Black else Flame,
                                    fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            OutlinedButton(
                                onClick = { isRegistering = false; message = "" },
                                modifier = Modifier.weight(1f).height(48.dp),
                                enabled = !busy
                            ) {
                                Text("SIGN IN", color = Flame, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Text(
                            if (isRegistering) "╔══ CREATE OWNER ACCOUNT"
                            else "╔══ OWNER ACCESS // SIGN IN",
                            color = Flame, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp, fontFamily = FontFamily.Monospace
                        )
                        Text(
                            if (isRegistering) "FIRST-TIME SETUP // CREATE YOUR PRIVATE OWNER ACCOUNT"
                            else "RETURNING OWNER // PRIVATE SIGN-IN",
                            color = Ash, fontSize = 10.sp, letterSpacing = 0.7.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        if (isRegistering) OutlinedTextField(value = displayName, onValueChange = { displayName = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true)
                        OutlinedTextField(value = email, onValueChange = {}, modifier = Modifier.fillMaxWidth(),
                            label = { Text("AUTHORIZED OWNER EMAIL") }, singleLine = true, readOnly = true)
                        OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        Button(
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            onClick = {
                                if (apiUrl.isBlank() || email.isBlank() || password.isBlank() || (isRegistering && displayName.isBlank())) {
                                    message = if (isRegistering) "Enter your name, API URL, email, and password."
                                        else "Enter your API URL, email, and password."
                                } else {
                                    busy = true
                                    scope.launch {
                                        try {
                                            api.saveApiBase(apiUrl)
                                            message = if (isRegistering) api.signUp(displayName.trim(), email.trim(), password) else api.signIn(email.trim(), password)
                                            signedIn = true
                                            password = ""
                                        } catch (error: Throwable) { reportError(error) }
                                        finally { busy = false }
                                    }
                                }
                            },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = Ember)
                        ) { Text(
                            if (busy) "ESTABLISHING SECURE LINK…"
                            else if (isRegistering) "▶  CREATE MY OWNER ACCOUNT"
                            else "▶  SIGN IN TO APRIL",
                            color = Color.Black, fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontFamily = FontFamily.Monospace
                        ) }
                        OutlinedButton(
                            onClick = { isRegistering = !isRegistering; message = "" },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isRegistering) "I ALREADY HAVE AN ACCOUNT — SIGN IN"
                                else "FIRST TIME HERE? — CREATE OWNER ACCOUNT",
                                color = Flame, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("WORKSPACES", color = Flame, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                scope.launch { api.signOut(); signedIn = false; workspaces = emptyList(); selectedWorkspace = null }
                            }) { Text("SIGN OUT", color = Ash) }
                        }
                        OutlinedTextField(value = newWorkspaceName, onValueChange = { newWorkspaceName = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("New workspace name") }, singleLine = true)
                        Button(onClick = {
                            scope.launch {
                                try {
                                    busy = true
                                    val created = api.createWorkspace(newWorkspaceName)
                                    newWorkspaceName = ""
                                    workspaces = api.workspaces()
                                    selectedWorkspace = created
                                    projects = emptyList()
                                    selectedProject = null
                                    message = "Workspace created."
                                } catch (error: Throwable) { reportError(error) }
                                finally { busy = false }
                            }
                        }, enabled = !busy && newWorkspaceName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Ember)) {
                            Text("CREATE WORKSPACE", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        workspaces.forEach { workspace ->
                            OutlinedButton(
                                onClick = {
                                    selectedWorkspace = workspace
                                    selectedProject = null
                                    selectedFile = null
                                    scope.launch {
                                        try { projects = api.projects(workspace.id); message = "Loaded ${workspace.name}." }
                                        catch (error: Throwable) { reportError(error) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (selectedWorkspace?.id == workspace.id) "●  ${workspace.name}" else workspace.name, color = if (selectedWorkspace?.id == workspace.id) Flame else Color.White) }
                        }
                        selectedWorkspace?.let { workspace ->
                            Text("PROJECTS // ${workspace.name}", color = Flame, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            OutlinedTextField(value = newProjectName, onValueChange = { newProjectName = it },
                                modifier = Modifier.fillMaxWidth(), label = { Text("New project name") }, singleLine = true)
                            Button(onClick = {
                                scope.launch {
                                    try {
                                        busy = true
                                        api.createProject(workspace.id, newProjectName, "python")
                                        newProjectName = ""
                                        projects = api.projects(workspace.id)
                                        message = "Project created."
                                    } catch (error: Throwable) { reportError(error) }
                                    finally { busy = false }
                                }
                            }, enabled = !busy && newProjectName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Ember)) {
                                Text("CREATE PROJECT", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            projects.forEach { project ->
                                OutlinedButton(onClick = {
                                    selectedProject = project
                                    selectedFile = null
                                    scope.launch {
                                        try { projectFiles = api.files(project.id); message = "Project opened." }
                                        catch (error: Throwable) { reportError(error) }
                                    }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selectedProject?.id == project.id) "▸ ${project.name}" else project.name, color = if (selectedProject?.id == project.id) Flame else Color.White)
                                }
                            }
                        }
                        selectedProject?.let { project ->
                            Text("EDITOR // ${project.name}", color = Flame, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            projectFiles.forEach { file ->
                                OutlinedButton(onClick = { selectedFile = file; editorContent = file.content },
                                    modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selectedFile?.id == file.id) "● ${file.path}" else file.path, color = Color.White)
                                }
                            }
                            OutlinedTextField(value = newFilePath, onValueChange = { newFilePath = it },
                                modifier = Modifier.fillMaxWidth(), label = { Text("New file path") }, singleLine = true)
                            OutlinedButton(onClick = {
                                scope.launch {
                                    try {
                                        val file = api.createFile(project.id, newFilePath, "# April project\n", "python")
                                        projectFiles = api.files(project.id)
                                        selectedFile = file
                                        editorContent = file.content
                                        message = "File created."
                                    } catch (error: Throwable) { reportError(error) }
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text("NEW PYTHON FILE", color = Flame) }
                            selectedFile?.let { file ->
                                Text(file.path, color = Ash, fontSize = 12.sp)
                                OutlinedTextField(value = editorContent, onValueChange = { editorContent = it },
                                    modifier = Modifier.fillMaxWidth().height(260.dp), label = { Text("Source code") },
                                    minLines = 8)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        scope.launch {
                                            try {
                                                busy = true
                                                selectedFile = api.updateFile(file.id, editorContent, "Edited in April mobile editor")
                                                projectFiles = api.files(project.id)
                                                message = "Saved. A new file version was recorded."
                                            } catch (error: Throwable) { reportError(error) }
                                            finally { busy = false }
                                        }
                                    }, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Ember)) {
                                        Text("SAVE", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            try {
                                                busy = true
                                                api.updateFile(file.id, editorContent, "Saved before cloud execution")
                                                val run = api.runFile(project.id, file.id)
                                                runOutput = "Queued run ${run.id}\nStatus: ${run.status}"
                                                for (attempt in 0 until 20) {
                                                    delay(1000)
                                                    val latest = api.runStatus(project.id, run.id)
                                                    runOutput = "Status: ${latest.status}\nExit: ${latest.exitCode ?: "—"}\n\n${latest.output}${latest.error?.let { "\n$it" } ?: ""}"
                                                    if (latest.status in listOf("succeeded", "failed", "timed_out")) break
                                                }
                                            } catch (error: Throwable) { reportError(error) }
                                            finally { busy = false }
                                        }
                                    }, enabled = !busy) { Text("RUN PYTHON", color = Flame) }
                                }
                                if (runOutput.isNotBlank()) {
                                    Text("CLOUD CONSOLE", color = Flame, fontWeight = FontWeight.Bold)
                                    Text(runOutput, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (message.isNotBlank()) Text(
                        message,
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(0xE6190B06), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        color = if (message.contains("failed", true) || message.contains("error", true) ||
                            message.contains("could not", true) || message.contains("invalid", true)) Ember else Flame,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("APRIL // PRIVATE BUILD ENVIRONMENT // v0.1", color = Ember, fontSize = 9.sp, letterSpacing = 1.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun QuestionHeadMark(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val head = Path().apply {
                moveTo(w * .50f, h * .06f)
                cubicTo(w * .28f, h * .06f, w * .18f, h * .24f, w * .20f, h * .48f)
                lineTo(w * .80f, h * .48f)
                cubicTo(w * .82f, h * .24f, w * .72f, h * .06f, w * .50f, h * .06f)
                close()
            }
            drawPath(head, Color(0xFF050505))
            drawPath(head, Ember, style = Stroke(width = 2.dp.toPx()))
            val shoulders = Path().apply {
                moveTo(w * .20f, h * .50f)
                lineTo(w * .05f, h * .92f)
                lineTo(w * .95f, h * .92f)
                lineTo(w * .80f, h * .50f)
                lineTo(w * .61f, h * .66f)
                lineTo(w * .50f, h * .56f)
                lineTo(w * .39f, h * .66f)
                close()
            }
            drawPath(shoulders, Color(0xFF100B09))
            drawPath(shoulders, Flame, style = Stroke(width = 2.dp.toPx()))
            drawLine(Ember, androidx.compose.ui.geometry.Offset(w * .50f, h * .58f),
                androidx.compose.ui.geometry.Offset(w * .50f, h * .90f), strokeWidth = 2.dp.toPx())
        }
        Text("?", color = Flame, fontSize = 48.sp, fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun CyberMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(132.dp)) {
        val w = size.width
        val h = size.height
        val hood = Path().apply {
            moveTo(w * .50f, h * .04f)
            cubicTo(w * .20f, h * .02f, w * .05f, h * .30f, w * .08f, h * .86f)
            lineTo(w * .26f, h * .98f)
            lineTo(w * .74f, h * .98f)
            lineTo(w * .92f, h * .86f)
            cubicTo(w * .95f, h * .30f, w * .80f, h * .02f, w * .50f, h * .04f)
            close()
        }
        drawPath(hood, Color(0xFF160A05))
        drawPath(hood, Ember, style = Stroke(width = 3.dp.toPx()))
        val face = Path().apply {
            moveTo(w * .25f, h * .34f)
            lineTo(w * .75f, h * .34f)
            lineTo(w * .70f, h * .72f)
            lineTo(w * .50f, h * .87f)
            lineTo(w * .30f, h * .72f)
            close()
        }
        drawPath(face, Color(0xFF090909))
        drawPath(face, Flame, style = Stroke(width = 2.dp.toPx()))
        drawLine(Flame, androidx.compose.ui.geometry.Offset(w * .32f, h * .48f), androidx.compose.ui.geometry.Offset(w * .46f, h * .52f), strokeWidth = 3.dp.toPx())
        drawLine(Flame, androidx.compose.ui.geometry.Offset(w * .54f, h * .52f), androidx.compose.ui.geometry.Offset(w * .68f, h * .48f), strokeWidth = 3.dp.toPx())
        drawLine(Ember, androidx.compose.ui.geometry.Offset(w * .50f, h * .54f), androidx.compose.ui.geometry.Offset(w * .50f, h * .68f), strokeWidth = 2.dp.toPx())
        drawLine(Ember, androidx.compose.ui.geometry.Offset(w * .37f, h * .75f), androidx.compose.ui.geometry.Offset(w * .63f, h * .75f), strokeWidth = 2.dp.toPx())
    }
}
