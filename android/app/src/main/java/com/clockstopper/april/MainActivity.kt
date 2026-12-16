package com.clockstopper.april

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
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
    var apiUrl by remember { mutableStateOf("https://april-api-anonymous-d721.vercel.app") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1B0B04), Void, Color(0xFF050505))))
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("APRIL", color = Flame, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.weight(1f))
                        Text(if (signedIn) "CONNECTED" else "PRIVATE WORKSHOP", color = Ash, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    Text("WE DO NOT FORGIVE.\nWE DO NOT FORGET.", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("EXPECT US.", color = Ember, fontSize = 26.sp, fontWeight = FontWeight.Black)

                    if (!signedIn) {
                        Text("SIGN IN TO APRIL", color = Flame, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        OutlinedTextField(
                            value = apiUrl, onValueChange = { apiUrl = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("April API URL") }, placeholder = { Text("https://your-api-host") },
                            singleLine = true
                        )
                        Text("The API URL is your deployed April backend address. Neon Auth is already configured.", color = Ash, fontSize = 12.sp)
                        if (isRegistering) OutlinedTextField(value = displayName, onValueChange = { displayName = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true)
                        OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Email") }, singleLine = true)
                        OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        Button(
                            onClick = {
                                if (apiUrl.isBlank() || email.isBlank() || password.isBlank()) {
                                    message = "Enter your API URL, email, and password."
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
                        ) { Text(if (busy) "CONNECTING…" else "SIGN IN", color = Color.Black, fontWeight = FontWeight.Bold) }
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
                    if (message.isNotBlank()) Text(message, color = Ash, fontSize = 12.sp)
                    Text("APRIL // OWNER-CONTROLLED", color = Ash, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
            }
        }
    }
}
