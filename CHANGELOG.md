# Changelog

## 1.11
- **Health reference** card in Measurements and Body weight (on by default; can be turned off in Profile → Body, and BMI can be hidden separately):
  - **Waist-to-height ratio** (adult reference, same for men and women): your value, whether it's within the recommended range (below 0.5) and the recommended waist for your height.
  - **BMI** (WHO adult ranges): your value, where it falls and the healthy weight range for your height, with a note that BMI doesn't tell muscle from fat.
  - Neutral wording and colours; general references, not a diagnosis.
- Height setting (cm or inches); the AI coach also sees it.

## 1.10
- **Body measurements** (Profile → Measurements): waist, hips, chest, shoulders, neck, arms (left/right), forearm, thighs (left/right), calf and body fat %, plus your own custom measurements (length or percentage).
- Log several measurements at once for any date (fill in only the ones you measured; the last value is shown as a hint).
- Each measurement has a chart with 1M / 3M / 6M / 1Y / All, the change since the first entry and the list of entries.
- cm or inches, following the kg/lb setting. Included in backups and visible to the AI coach.
- Fix: the AI coach's training summary left out body weight when no workouts were logged yet.
- Database version 5 (automatic migration).

## 1.9
- **Weight increases scale with the weight**: suggestions aim for about +5% on legs and glutes and +2.5% elsewhere, rounded to a whole number of the exercise's weight steps (at least one), or to the next dumbbell your gym has. E.g. leg press at 200 kg → 210 kg instead of 205 kg; bench press at 80 kg → 82.5 kg.
- **More reliable weight steps**: steps learned from your history ignore one-off oddities (e.g. a single 44 → 44.5 kg entry no longer makes the step 0.5 kg) and merge kg/lb rounding differences (2.2 / 2.3 kg → one step).
- Barbell, EZ-bar and Smith exercises always use the step allowed by your gym's plates.

## 1.8
- **Dumbbells per gym**: each gym has its list of available dumbbells (defaults 1–10 kg in 1 kg steps, then 12, 14, 16…; editable). Suggestions for dumbbell exercises only propose weights you can actually make (e.g. 2 × 10 kg → 2 × 12 kg, never 2 × 11 kg).
- **Logged weight per exercise**: choose whether you log the weight of one dumbbell or the total of both (⋮ → Logged weight), with a default in **Gyms & plates**. Suggestions show the weight of each dumbbell, e.g. "24 kg (2 × 12 kg)". Single-dumbbell exercises (one-arm row, concentration curl, goblet squat…) default to one dumbbell.
- **Big jumps → more reps first**: when the next available weight is a big jump, suggestions ask for a few extra reps (up to 6) at the current weight until you could still do the bottom of your rep range at the new weight, then suggest the jump.
- Suggestions never propose a deload right after a session that was better than the previous one, nor while you already reach the top of your rep range.
- The rep range is inferred from your sessions at previous weights, so extra reps before a big jump don't make it creep upwards.

## 1.7
- **Plate calculator**: shows which plates to load (drawn on the bar, with per-side list) for any weight, counting the bar's weight or none for plate-loaded machines, loading on both sides or one side. When your plates can't make the exact weight, it shows the closest options below and above. Open it from an exercise's menu during a workout (it can apply the weight to the remaining sets) or from **Profile**.
- **Gyms & plates**: set up each gym with its own plates (and how many pairs), bars and unit (kg/lb); the app remembers which bar each exercise uses. Included in backups.
- **Better progression suggestions**, tested against a real training history:
  - No more "deload 10%" while progressing: more reps at the same weight now counts as progress, reaching the top of the rep range is checked first, and lowering the weight yourself no longer triggers further deload suggestions.
  - Long breaks (21+ days) suggest picking up where you left off instead of counting as a stall.
  - Weight steps are learned from your history (e.g. machines that go up 2.25 kg) or from your gym's plates.
  - Reps after a weight increase are estimated from your 1RM; the routine's target reps define the rep range.
- **Workouts left open**: when finishing long after your last set, the app offers to end the workout at that time. The duration of finished workouts can now be edited (tap it in edit mode).
- Workout titles are trimmed when finishing.
- Database version 4 (stores when each set was completed; automatic migration).

## 1.6
- Progress by routine now groups workouts by **routine**, not by title:
  - Workouts started from a routine are linked to it and stay in its charts even if you rename them, add or remove exercises mid-workout, or edit the routine later.
  - Older and imported workouts (e.g. from Hevy) are matched by their **exercises**, comparing with the routine and its recent sessions, so the same routine with different titles ends up in the same chart.
- Fix the grouping by hand in the workout details (**⋮ → Routine of this workout**); the details also show which routine a workout belongs to.
- Automatically detected routines can be saved as real routines with one tap.
- Each session in the list shows how many exercises were added or removed compared with the previous one, to explain jumps in volume.
- Database version 3 (automatic migration, no data loss).

## 1.5
- New **Progress by routine** screen: total volume and total sets of each routine over time, with average, best and change for the selected period, plus the list of sessions.
- Open it from a routine's menu (**View progress**) or from **Profile**.
- Workouts are grouped by name, so workouts imported from Hevy are included.

## 1.4
- 11 new exercises in the catalog (Bench Press (Smith), Iso-Lateral Chest Press, Chest Supported Incline Row, Chest Supported T Bar Row, Iso-Lateral High Row, Seated Lateral Raise, Leg Press Horizontal, Standing Calf Raise (Smith), Decline Crunch (Weighted), Cycling, Walking).
- Custom exercises with the same name are automatically converted into the catalog ones, keeping their history.
- The file picker for imports accepts any file (the Hevy CSV appeared greyed out in some file managers).

## 1.3
- Import workout history from Hevy (CSV file).

## 1.2
- Optional AI coach powered by Google Gemini (free tier).
- Automatic progression suggestions during workouts.
- Exercise photos (downloaded on demand) and a shortcut to technique videos on YouTube.

## 1.1
- Six languages: Portuguese, English, Spanish, French, German and Italian.
- Translated exercises, muscle groups and equipment; dates and numbers in each country's format.

## 1.0
- First version: workouts, routines, rest timer, personal records with alerts, per-exercise charts, statistics, body weight and backups.
