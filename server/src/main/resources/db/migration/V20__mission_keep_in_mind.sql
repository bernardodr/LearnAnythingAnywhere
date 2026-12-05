-- The mission card's "Keep in mind" and "Saving for later" (issue #89): the preface moves to prompt v4 (both the
-- interview and its draft), which always fills them. Only a route still on v3 moves: an owner's choice stays.
UPDATE model_routes SET prompt_version = 'v4' WHERE task = 'MISSION_INTERVIEW' AND prompt_version = 'v3';
