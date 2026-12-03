// ============================================================================
// Inventra CollegeAsset-Vault  -  CG module (Computer Graphics, OpenGL / GLUT)
// 3D model of the PC lab with 12 workstations. It reads data/lab_status.csv,
// which the Java dashboard writes, and reloads it automatically when it changes.
//   CO2: transformations   CO4: camera and projection   CO5: line clipping
//   CO6: lighting and texture
// Build (Linux)  : g++ -std=c++11 cg/lab3d.cpp -o cg/lab3d -lglut -lGLU -lGL
// Build (Windows): g++ -std=c++11 cg/lab3d.cpp -o cg/lab3d.exe -lfreeglut -lopengl32 -lglu32
// Run            : cg/lab3d [path/to/lab_status.csv]
// ============================================================================
#include <GL/glut.h>
#include <GL/glu.h>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <ctime>
#include <sys/stat.h>

#define PI 3.14159265f
#define TOTAL 12

// ---------------- GLOBAL STATE ----------------

// 0 = working, 1 = faulty, 2 = inspection (same codes as the Java and C++ modules)
int pcStatus[TOTAL] = {0,0,1,0, 0,0,0,2, 1,0,0,0};
const char* STATUS_NAME[] = {"Working", "Faulty", "Inspection"};

int selectedPC = 0;
int winW = 1100, winH = 750;

bool show3D = true, perspective = true, lighting = true, textureOn = true;
bool mirrorPC = false, individualView = false;

float cameraAngle = 35.0f, cameraHeight = 11.0f, cameraDistance = 19.0f;
float objectRotation = 0, objectScale = 1.0f, moveX = 0, moveZ = 0;

GLuint screenTexture;

const char* statusPath = "../data/lab_status.csv";
time_t lastModified = 0;

// ---------------- LIVE DATA FROM THE JAVA DASHBOARD ----------------

// Lines look like: pcNumber,statusCode,assetId   (lines starting with # are comments)
void loadStatusFile()
{
    FILE* f = fopen(statusPath, "r");
    if (!f) return;

    char line[128];
    while (fgets(line, sizeof line, f))
    {
        int pc, code;
        if (line[0] == '#') continue;
        if (sscanf(line, "%d,%d", &pc, &code) == 2 &&
            pc >= 1 && pc <= TOTAL && code >= 0 && code <= 2)
            pcStatus[pc - 1] = code;
    }
    fclose(f);
}

void poll(int)
{
    struct stat info;
    if (stat(statusPath, &info) == 0 && info.st_mtime != lastModified)
    {
        lastModified = info.st_mtime;
        loadStatusFile();
        glutPostRedisplay();
    }
    glutTimerFunc(1000, poll, 0);
}

// ---------------- TEXT ----------------

void text(float x, float y, const char *str)
{
    glRasterPos2f(x, y);
    while (*str) glutBitmapCharacter(GLUT_BITMAP_HELVETICA_18, *str++);
}

void smallText(float x, float y, const char *str)
{
    glRasterPos2f(x, y);
    while (*str) glutBitmapCharacter(GLUT_BITMAP_HELVETICA_12, *str++);
}

void text3D(float x, float y, float z, const char *str)
{
    glRasterPos3f(x, y, z);
    while (*str) glutBitmapCharacter(GLUT_BITMAP_HELVETICA_12, *str++);
}

// ---------------- BASIC 3D OBJECTS ----------------

void cube(float x, float y, float z, float sx, float sy, float sz)
{
    glPushMatrix();
    glTranslatef(x, y, z);
    glScalef(sx, sy, sz);
    glutSolidCube(1);
    glPopMatrix();
}

void sphere(float x, float y, float z, float r)
{
    glPushMatrix();
    glTranslatef(x, y, z);
    glutSolidSphere(r, 20, 20);
    glPopMatrix();
}

void cylinder(float x, float y, float z, float radius, float height)
{
    static GLUquadric *q = gluNewQuadric();   // created once, not on every frame

    glPushMatrix();
    glTranslatef(x, y, z);
    glRotatef(-90, 1, 0, 0);
    gluCylinder(q, radius, radius, height, 24, 8);
    glPopMatrix();
}

// ---------------- CO6: TEXTURE ----------------

void createTexture()
{
    unsigned char data[64 * 64 * 3];

    for (int y = 0; y < 64; y++)
        for (int x = 0; x < 64; x++)
        {
            int i = (y * 64 + x) * 3;
            bool pattern = ((x / 8 + y / 8) % 2 == 0);

            data[i]     = pattern ? 20 : 5;
            data[i + 1] = pattern ? 130 : 45;
            data[i + 2] = pattern ? 230 : 100;
        }

    glGenTextures(1, &screenTexture);
    glBindTexture(GL_TEXTURE_2D, screenTexture);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, 64, 64, 0, GL_RGB, GL_UNSIGNED_BYTE, data);
}

// ---------------- WORKSTATION PARTS ----------------
// The desk top is at y = -0.025. Parts sit on it.

void drawMonitor()
{
    glPushMatrix();
    glTranslatef(0, -0.42f, 0);      // lowers the monitor so its stand rests on the desk

    glColor3f(0.12f, 0.14f, 0.18f);
    cube(0, 1.35f, 0, 1.5f, 1.05f, 0.16f);

    glPushMatrix();
    glTranslatef(0, 1.35f, 0.085f);

    if (textureOn)
    {
        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, screenTexture);
        glColor3f(1, 1, 1);
    }
    else
        glColor3f(0.05f, 0.35f, 0.8f);

    glNormal3f(0, 0, 1);             // the screen quad needs its own normal for correct lighting

    glBegin(GL_QUADS);
        if (textureOn) glTexCoord2f(0, 0);
        glVertex3f(-0.65f, -0.4f, 0);
        if (textureOn) glTexCoord2f(1, 0);
        glVertex3f(0.65f, -0.4f, 0);
        if (textureOn) glTexCoord2f(1, 1);
        glVertex3f(0.65f, 0.4f, 0);
        if (textureOn) glTexCoord2f(0, 1);
        glVertex3f(-0.65f, 0.4f, 0);
    glEnd();

    glDisable(GL_TEXTURE_2D);
    glPopMatrix();

    glColor3f(0.35f, 0.35f, 0.4f);
    cube(0, 0.72f, 0, 0.18f, 0.35f, 0.15f);
    cube(0, 0.51f, 0, 0.65f, 0.08f, 0.35f);

    glPopMatrix();
}

void drawKeyboard()
{
    glColor3f(0.12f, 0.12f, 0.15f);
    cube(0, 0.08f, 0, 1.0f, 0.08f, 0.36f);

    glColor3f(0.85f, 0.85f, 0.85f);

    for (int i = 0; i < 10; i++)
        for (int j = 0; j < 3; j++)
        {
            glPushMatrix();
            glTranslatef(-0.42f + i * 0.09f, 0.14f, -0.1f + j * 0.09f);
            glutSolidCube(0.055f);
            glPopMatrix();
        }
}

void drawMouse()
{
    glColor3f(0.15f, 0.15f, 0.18f);

    glPushMatrix();
    glTranslatef(0.7f, 0.14f, 0.65f);
    glScalef(0.18f, 0.09f, 0.25f);
    glutSolidSphere(1, 20, 20);
    glPopMatrix();
}

void drawCPU()
{
    glColor3f(0.20f, 0.22f, 0.26f);
    cube(1.05f, 0.55f, -0.1f, 0.45f, 1.0f, 0.75f);

    glColor3f(0.65f, 0.65f, 0.7f);
    cube(1.05f, 0.5f, 0.285f, 0.23f, 0.025f, 0.02f);

    glColor3f(0.1f, 1.0f, 0.2f);
    sphere(1.05f, 0.75f, 0.3f, 0.045f);
}

void drawChair()
{
    glColor3f(0.15f, 0.17f, 0.2f);

    cube(0, -0.5f, 1.8f, 0.9f, 0.12f, 0.8f);
    cube(0, 0.0f, 2.15f, 0.9f, 0.9f, 0.12f);
    cylinder(0, -1.0f, 1.8f, 0.07f, 0.5f);

    for (int i = -1; i <= 1; i += 2)
    {
        cube(i * 0.35f, -0.95f, 1.5f, 0.08f, 0.9f, 0.08f);   // legs reach the floor (y = -1.4)
        cube(i * 0.35f, -0.95f, 2.1f, 0.08f, 0.9f, 0.08f);
    }
}

// ---------------- COMPLETE WORKSTATION ----------------

void drawWorkstation(int id)
{
    glPushMatrix();

    // CO2: transformations
    glRotatef(objectRotation, 0, 1, 0);
    glScalef(objectScale, objectScale, objectScale);

    if (id == selectedPC && mirrorPC)
        glScalef(-1, 1, 1);

    glTranslatef(moveX, 0, moveZ);

    // Desk
    glColor3f(0.48f, 0.27f, 0.13f);
    cube(0, -0.1f, 0, 3.2f, 0.15f, 2.2f);

    // Desk legs: from the floor (y = -1.4) up to the desk
    glColor3f(0.2f, 0.2f, 0.23f);
    cube(-1.3f, -0.785f, -0.8f, 0.12f, 1.23f, 0.12f);
    cube( 1.3f, -0.785f, -0.8f, 0.12f, 1.23f, 0.12f);
    cube(-1.3f, -0.785f,  0.8f, 0.12f, 1.23f, 0.12f);
    cube( 1.3f, -0.785f,  0.8f, 0.12f, 1.23f, 0.12f);

    drawMonitor();

    glPushMatrix();
    glTranslatef(-0.1f, 0, 0.65f);
    drawKeyboard();
    glPopMatrix();

    drawMouse();
    drawCPU();
    drawChair();

    // Status indicator
    if (pcStatus[id] == 0) glColor3f(0, 1, 0);
    else if (pcStatus[id] == 1) glColor3f(1, 0, 0);
    else glColor3f(1, 0.55f, 0);

    sphere(-1.3f, 0.05f, 0.9f, 0.1f);

    // Selection outline
    if (id == selectedPC)
    {
        glDisable(GL_LIGHTING);
        glColor3f(0.1f, 0.7f, 1);

        glPushMatrix();
        glTranslatef(0, 0.1f, 0);
        glScalef(3.5f, 2.1f, 3.0f);
        glutWireCube(1);
        glPopMatrix();

        if (lighting) glEnable(GL_LIGHTING);
    }

    glPopMatrix();
}

// ---------------- COMPLETE 3D LAB ----------------

void drawLab()
{
    glDisable(GL_LIGHTING);

    // Floor (top surface at y = -1.4)
    glColor3f(0.18f, 0.2f, 0.23f);
    cube(0, -1.5f, 0, 28, 0.2f, 24);

    // Floor grid
    glColor3f(0.35f, 0.38f, 0.42f);
    glBegin(GL_LINES);
    for (int i = -14; i <= 14; i += 2)
    {
        glVertex3f(i, -1.38f, -12);
        glVertex3f(i, -1.38f, 12);
        glVertex3f(-14, -1.38f, i);
        glVertex3f(14, -1.38f, i);
    }
    glEnd();

    // Back wall and side walls
    glColor3f(0.25f, 0.29f, 0.36f);
    cube(0, 4, -12, 28, 11, 0.25f);

    glColor3f(0.20f, 0.24f, 0.30f);
    cube(-14, 4, 0, 0.25f, 11, 24);
    cube(14, 4, 0, 0.25f, 11, 24);

    // Ceiling and lights: only drawn when the camera is below the ceiling,
    // otherwise the ceiling would hide the whole lab from above.
    if (cameraHeight < 9.0f)
    {
        glColor3f(0.3f, 0.32f, 0.37f);
        cube(0, 9.5f, 0, 28, 0.2f, 24);

        glColor3f(0.9f, 0.9f, 0.7f);
        for (int i = -1; i <= 1; i++)
            cube(i * 7, 9.3f, -3, 2.0f, 0.08f, 0.8f);
    }

    if (lighting) glEnable(GL_LIGHTING);

    // 12 workstations in 3 rows and 4 columns (front wall removed to show the whole lab)
    for (int i = 0; i < TOTAL; i++)
    {
        int row = i / 4, col = i % 4;
        float x = -9.0f + col * 6.0f;
        float z = -7.0f + row * 7.0f;

        glPushMatrix();
        glTranslatef(x, 0, z);
        drawWorkstation(i);

        glDisable(GL_LIGHTING);
        glColor3f(1, 1, 1);

        char label[30];
        sprintf(label, "PC %d", i + 1);
        text3D(-0.3f, 2.8f, 0, label);

        if (lighting) glEnable(GL_LIGHTING);
        glPopMatrix();
    }

    glDisable(GL_LIGHTING);
}

// ---------------- CO5: COHEN-SUTHERLAND LINE CLIPPING ----------------

int outCode(float x, float y, float xmin, float ymin, float xmax, float ymax)
{
    int c = 0;
    if (x < xmin) c |= 1;
    if (x > xmax) c |= 2;
    if (y < ymin) c |= 4;
    if (y > ymax) c |= 8;
    return c;
}

// Clips the line to the window. Returns false if nothing of the line is visible.
bool clipLine(float &x1, float &y1, float &x2, float &y2,
              float xmin, float ymin, float xmax, float ymax)
{
    int c1 = outCode(x1, y1, xmin, ymin, xmax, ymax);
    int c2 = outCode(x2, y2, xmin, ymin, xmax, ymax);

    while (true)
    {
        if (!(c1 | c2)) return true;     // both inside
        if (c1 & c2) return false;       // both on the same outside side

        int out = c1 ? c1 : c2;
        float x, y;

        if (out & 8)      { x = x1 + (x2 - x1) * (ymax - y1) / (y2 - y1); y = ymax; }
        else if (out & 4) { x = x1 + (x2 - x1) * (ymin - y1) / (y2 - y1); y = ymin; }
        else if (out & 2) { y = y1 + (y2 - y1) * (xmax - x1) / (x2 - x1); x = xmax; }
        else              { y = y1 + (y2 - y1) * (xmin - x1) / (x2 - x1); x = xmin; }

        if (out == c1) { x1 = x; y1 = y; c1 = outCode(x1, y1, xmin, ymin, xmax, ymax); }
        else           { x2 = x; y2 = y; c2 = outCode(x2, y2, xmin, ymin, xmax, ymax); }
    }
}

void clippingDemo()
{
    const float xmin = 0.2f, xmax = 1.2f, ymin = -0.85f, ymax = -0.45f;
    float x1 = 0.0f, y1 = -0.9f, x2 = 1.4f, y2 = -0.4f;

    // clipping window
    glColor3f(1, 0.9f, 0.2f);
    glBegin(GL_LINE_LOOP);
        glVertex2f(xmin, ymin); glVertex2f(xmax, ymin);
        glVertex2f(xmax, ymax); glVertex2f(xmin, ymax);
    glEnd();

    // original line (grey)
    glColor3f(0.55f, 0.55f, 0.55f);
    glBegin(GL_LINES);
        glVertex2f(x1, y1); glVertex2f(x2, y2);
    glEnd();

    // visible part after clipping (green)
    if (clipLine(x1, y1, x2, y2, xmin, ymin, xmax, ymax))
    {
        glColor3f(0, 1, 0);
        glLineWidth(3);
        glBegin(GL_LINES);
            glVertex2f(x1, y1); glVertex2f(x2, y2);
        glEnd();
        glLineWidth(1);
    }
}

// ---------------- 2D VIEW ----------------

void draw2D()
{
    glDisable(GL_LIGHTING);
    glDisable(GL_DEPTH_TEST);

    glMatrixMode(GL_PROJECTION);
    glLoadIdentity();
    glOrtho(-1.5, 1.5, -1, 1, -1, 1);

    glMatrixMode(GL_MODELVIEW);
    glLoadIdentity();

    glColor3f(0.1f, 0.8f, 1);
    text(-1.4f, 0.85f, "COLLEGE ASSET VAULT - 2D VIEW");

    // legend
    const float lx[3] = {0.15f, 0.55f, 0.95f};
    for (int k = 0; k < 3; k++)
    {
        glColor3f(k == 0 ? 0.1f : 1.0f, k == 0 ? 0.8f : (k == 1 ? 0.1f : 0.55f), k == 0 ? 0.2f : 0.0f);
        glBegin(GL_QUADS);
            glVertex2f(lx[k], 0.85f); glVertex2f(lx[k] + 0.05f, 0.85f);
            glVertex2f(lx[k] + 0.05f, 0.9f); glVertex2f(lx[k], 0.9f);
        glEnd();
        glColor3f(1, 1, 1);
        smallText(lx[k] + 0.08f, 0.85f, STATUS_NAME[k]);
    }

    for (int i = 0; i < TOTAL; i++)
    {
        int row = i / 4, col = i % 4;
        float x = -0.95f + col * 0.62f;
        float y = 0.55f - row * 0.35f;

        int s = pcStatus[i];
        glColor3f(s == 0 ? 0.1f : 1.0f, s == 0 ? 0.8f : (s == 1 ? 0.1f : 0.55f), s == 0 ? 0.2f : 0.0f);

        glBegin(GL_QUADS);
            glVertex2f(x - 0.13f, y - 0.07f); glVertex2f(x + 0.13f, y - 0.07f);
            glVertex2f(x + 0.13f, y + 0.07f); glVertex2f(x - 0.13f, y + 0.07f);
        glEnd();

        if (i == selectedPC)
        {
            glColor3f(1, 1, 1);
            glLineWidth(3);
            glBegin(GL_LINE_LOOP);
                glVertex2f(x - 0.14f, y - 0.08f); glVertex2f(x + 0.14f, y - 0.08f);
                glVertex2f(x + 0.14f, y + 0.08f); glVertex2f(x - 0.14f, y + 0.08f);
            glEnd();
            glLineWidth(1);
        }

        char label[15];
        sprintf(label, "PC %d", i + 1);
        glColor3f(1, 1, 1);
        text(x - 0.06f, y - 0.02f, label);
    }

    glColor3f(1, 1, 1);
    text(-1.4f, -0.55f, "CO5: Cohen-Sutherland Clipping Demo");
    smallText(-1.4f, -0.68f, "Yellow = clip window, grey = original line, green = visible part");

    clippingDemo();

    glColor3f(1, 1, 1);
    smallText(-1.4f, -0.95f, "V: 3D view   Arrows: select PC   1/2/3: set status (preview)   F: reload from Java");

    glEnable(GL_DEPTH_TEST);
}

// ---------------- 3D HUD (text on top of the 3D scene) ----------------

void drawHUD()
{
    glMatrixMode(GL_PROJECTION);
    glPushMatrix();
    glLoadIdentity();
    gluOrtho2D(0, winW, 0, winH);

    glMatrixMode(GL_MODELVIEW);
    glPushMatrix();
    glLoadIdentity();

    glDisable(GL_LIGHTING);
    glDisable(GL_DEPTH_TEST);

    char buf[160];
    sprintf(buf, "Selected: PC %d  [%s]     N / B: next / previous PC     1 / 2 / 3: set status (preview)",
            selectedPC + 1, STATUS_NAME[pcStatus[selectedPC]]);
    glColor3f(1, 1, 1);
    smallText(12, winH - 20, buf);

    smallText(12, 28, "V: 2D view   P/O: perspective/ortho   L: light   T: texture   I: single PC   M: mirror   R: reset   F: reload");
    smallText(12, 10, "Arrows + PgUp/PgDn: camera   Q/E: rotate   W/A/S/D: move   + / -: scale   Esc: exit");

    glEnable(GL_DEPTH_TEST);

    glMatrixMode(GL_PROJECTION);
    glPopMatrix();
    glMatrixMode(GL_MODELVIEW);
    glPopMatrix();
}

// ---------------- CO4: CAMERA ----------------

void draw3D()
{
    glEnable(GL_DEPTH_TEST);

    glMatrixMode(GL_PROJECTION);
    glLoadIdentity();

    double aspect = (double)winW / (double)winH;     // follows the real window size

    if (perspective)
        gluPerspective(55, aspect, 0.5, 100);
    else
        glOrtho(-13 * aspect, 13 * aspect, -13, 13, 0.5, 100);

    glMatrixMode(GL_MODELVIEW);
    glLoadIdentity();

    float dist = individualView ? cameraDistance * 0.35f : cameraDistance;
    float targetY = individualView ? 0.5f : 2.0f;

    gluLookAt(dist * sin(cameraAngle * PI / 180), cameraHeight, dist * cos(cameraAngle * PI / 180),
              0, targetY, 0,
              0, 1, 0);

    if (lighting)
    {
        glEnable(GL_LIGHTING);
        glEnable(GL_LIGHT0);
        glEnable(GL_COLOR_MATERIAL);

        GLfloat pos[] = {0, 12, 5, 1};
        GLfloat ambient[] = {0.45f, 0.45f, 0.45f, 1};

        glLightfv(GL_LIGHT0, GL_POSITION, pos);
        glLightfv(GL_LIGHT0, GL_AMBIENT, ambient);
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);
    }
    else
        glDisable(GL_LIGHTING);

    if (individualView)
        drawWorkstation(selectedPC);      // drawn at the origin, so it is centred
    else
        drawLab();
}

// ---------------- DISPLAY ----------------

void display()
{
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

    if (show3D)
    {
        draw3D();
        drawHUD();
    }
    else
        draw2D();

    glutSwapBuffers();
}

void reshape(int w, int h)
{
    if (h == 0) h = 1;
    winW = w;
    winH = h;
    glViewport(0, 0, w, h);
}

// ---------------- CONTROLS ----------------

void keyboard(unsigned char key, int, int)
{
    switch (key)
    {
        case 'v': case 'V': show3D = !show3D; break;
        case 'p': case 'P': perspective = true; break;
        case 'o': case 'O': perspective = false; break;
        case 'l': case 'L': lighting = !lighting; break;
        case 't': case 'T': textureOn = !textureOn; break;
        case 'i': case 'I': individualView = !individualView; break;
        case 'q': case 'Q': objectRotation -= 10; break;
        case 'e': case 'E': objectRotation += 10; break;
        case 'a': case 'A': moveX -= 0.2f; break;
        case 'd': case 'D': moveX += 0.2f; break;
        case 'w': case 'W': moveZ -= 0.2f; break;
        case 's': case 'S': moveZ += 0.2f; break;
        case '+': case '=': objectScale += 0.1f; break;
        case '-': if (objectScale > 0.3f) objectScale -= 0.1f; break;
        case 'm': case 'M': mirrorPC = !mirrorPC; break;

        case 'n': case 'N': selectedPC = (selectedPC + 1) % TOTAL; break;
        case 'b': case 'B': selectedPC = (selectedPC + TOTAL - 1) % TOTAL; break;

        case '1': pcStatus[selectedPC] = 0; break;
        case '2': pcStatus[selectedPC] = 1; break;
        case '3': pcStatus[selectedPC] = 2; break;

        case 'f': case 'F': loadStatusFile(); break;

        case 'r': case 'R':
            cameraAngle = 35; cameraHeight = 11; cameraDistance = 19;
            objectRotation = 0; objectScale = 1; moveX = 0; moveZ = 0;
            mirrorPC = false; individualView = false;
            break;

        case 27: exit(0);
    }
    glutPostRedisplay();
}

void specialKeys(int key, int, int)
{
    if (key == GLUT_KEY_LEFT)
    {
        if (show3D) cameraAngle -= 5; else selectedPC = (selectedPC + 11) % 12;
    }
    if (key == GLUT_KEY_RIGHT)
    {
        if (show3D) cameraAngle += 5; else selectedPC = (selectedPC + 1) % 12;
    }
    if (key == GLUT_KEY_UP)
    {
        if (show3D) cameraHeight += 0.5f; else selectedPC = (selectedPC + 8) % 12;
    }
    if (key == GLUT_KEY_DOWN)
    {
        if (show3D) cameraHeight -= 0.5f; else selectedPC = (selectedPC + 4) % 12;
    }
    if (key == GLUT_KEY_PAGE_UP) cameraDistance -= 1;
    if (key == GLUT_KEY_PAGE_DOWN) cameraDistance += 1;

    if (cameraDistance < 5) cameraDistance = 5;

    glutPostRedisplay();
}

// ---------------- INITIALIZATION ----------------

void init()
{
    glClearColor(0.04f, 0.05f, 0.09f, 1);
    glEnable(GL_DEPTH_TEST);
    glEnable(GL_NORMALIZE);
    glShadeModel(GL_SMOOTH);
    createTexture();
}

int main(int argc, char **argv)
{
    glutInit(&argc, argv);
    if (argc > 1) statusPath = argv[1];

    glutInitDisplayMode(GLUT_DOUBLE | GLUT_RGB | GLUT_DEPTH);
    glutInitWindowSize(winW, winH);
    glutInitWindowPosition(100, 50);
    glutCreateWindow("COLLEGE ASSET VAULT - COMPLETE 3D LAB");

    init();
    loadStatusFile();

    glutDisplayFunc(display);
    glutReshapeFunc(reshape);
    glutKeyboardFunc(keyboard);
    glutSpecialFunc(specialKeys);
    glutTimerFunc(1000, poll, 0);

    glutMainLoop();
    return 0;
}
